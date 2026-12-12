package com.community.volunteer.service.impl;

import com.community.volunteer.dto.CertificateViewDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.exception.UnauthorizedAccessException;
import com.community.volunteer.repository.CertificateRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.service.CertificateService;
import com.community.volunteer.service.NotificationService;
import com.community.volunteer.util.CertificatePdfGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Implementation of CertificateService enforcing completion + present-attendance eligibility,
 * unique certificate numbering, and volunteer ownership checks.
 */
@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepository;
    private final RegistrationRepository registrationRepository;
    private final NotificationService notificationService;
    private final CertificatePdfGenerator pdfGenerator;

    @Override
    @Transactional
    public void issueCertificateIfEligible(Registration registration) {
        if (registration == null || registration.getEvent() == null || registration.getVolunteer() == null) {
            return;
        }
        Event event = registration.getEvent();
        Attendance attendance = registration.getAttendance();

        if (event.getStatus() != EventStatus.COMPLETED
                || registration.getStatus() != RegistrationStatus.APPROVED
                || attendance == null
                || !attendance.isPresent()) {
            return;
        }

        User volunteer = registration.getVolunteer();
        if (certificateRepository.existsByVolunteerIdAndEventId(volunteer.getId(), event.getId())) {
            return;
        }

        String certNumber = generateUniqueCertificateNumber(event.getId(), volunteer.getId());
        Certificate cert = Certificate.builder()
                .volunteer(volunteer)
                .event(event)
                .certificateNumber(certNumber)
                .issuedDate(LocalDate.now())
                .hours(attendance.getHoursCompleted())
                .build();
        certificateRepository.save(cert);

        String message = String.format(
                "Your participation certificate (%s) for '%s' is now available to download!",
                certNumber, event.getName());
        notificationService.notifyUser(
                volunteer,
                message,
                NotificationType.CERTIFICATE_AVAILABLE,
                "Volunteer Certificate Available: " + event.getName());
    }

    @Override
    @Transactional
    public void syncCertificateForRegistration(Registration registration) {
        if (registration == null || registration.getEvent() == null || registration.getVolunteer() == null) {
            return;
        }
        Event event = registration.getEvent();
        if (event.getStatus() != EventStatus.COMPLETED) {
            return;
        }
        Attendance attendance = registration.getAttendance();
        var existingOpt = certificateRepository.findByVolunteerIdAndEventId(
                registration.getVolunteer().getId(), event.getId());

        if (registration.getStatus() != RegistrationStatus.APPROVED || attendance == null || !attendance.isPresent()) {
            existingOpt.ifPresent(certificateRepository::delete);
            return;
        }

        if (existingOpt.isPresent()) {
            Certificate cert = existingOpt.get();
            cert.setHours(attendance.getHoursCompleted());
            certificateRepository.save(cert);
        } else {
            issueCertificateIfEligible(registration);
        }
    }

    @Override
    @Transactional
    public void issueCertificatesForCompletedEvent(Long eventId) {
        List<Registration> approvedRegs =
                registrationRepository.findByEventIdAndStatus(eventId, RegistrationStatus.APPROVED);
        for (Registration reg : approvedRegs) {
            issueCertificateIfEligible(reg);
        }
    }

    @Override
    @Transactional
    public List<CertificateViewDto> getVolunteerCertificates(Long volunteerId) {
        // Sync any completed + present registrations (e.g., seeded records)
        List<Registration> volunteerRegs =
                registrationRepository.findByVolunteerIdOrderByRegisteredAtDesc(volunteerId);
        for (Registration reg : volunteerRegs) {
            issueCertificateIfEligible(reg);
        }

        return certificateRepository.findByVolunteerIdOrderByIssuedDateDesc(volunteerId)
                .stream()
                .map(CertificateViewDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CertificateViewDto getCertificateForVolunteer(Long volunteerId, Long certificateId) {
        Certificate cert = getOwnedCertificate(volunteerId, certificateId);
        return CertificateViewDto.from(cert);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generateCertificatePdf(Long volunteerId, Long certificateId) {
        CertificateViewDto dto = getCertificateForVolunteer(volunteerId, certificateId);
        return pdfGenerator.generate(dto);
    }

    private Certificate getOwnedCertificate(Long volunteerId, Long certificateId) {
        Certificate cert = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found with id: " + certificateId));
        if (!cert.getVolunteer().getId().equals(volunteerId)) {
            throw new UnauthorizedAccessException("You are not authorized to access this certificate.");
        }
        return cert;
    }

    private String generateUniqueCertificateNumber(Long eventId, Long volunteerId) {
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return String.format("CERT-%d-%d-%d-%s", LocalDate.now().getYear(), eventId, volunteerId, suffix);
    }
}
