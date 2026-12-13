package com.bcet.club.service.impl;

import com.bcet.club.dto.CertificateConfigFormDto;
import com.bcet.club.dto.CertificateViewDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.CertificateService;
import com.bcet.club.service.NotificationService;
import com.bcet.club.util.CertificatePdfGenerator;
import com.bcet.club.util.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Implementation of CertificateService enforcing strict certificate eligibility:
 * only students marked PRESENT on a COMPLETED event with certificateEnabled=true receive certificates.
 */
@Service
@RequiredArgsConstructor
public class CertificateServiceImpl implements CertificateService {

    private final CertificateRepository certificateRepository;
    private final CertificateConfigRepository certificateConfigRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final ClubMembershipRepository membershipRepository;
    private final CertificatePdfGenerator pdfGenerator;
    private final FileStorageService fileStorageService;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public int publishCertificatesForEvent(Long eventId, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceClubAccess(event, actorId, isSuperAdmin);

        if (event.getStatus() != EventStatus.COMPLETED) {
            throw new BusinessException("Certificates can only be issued after the event is marked COMPLETED.");
        }
        if (!event.isCertificateEnabled()) {
            throw new BusinessException("Certificates are disabled for this event.");
        }

        List<Registration> approvedRegs =
                registrationRepository.findByEventIdAndStatus(eventId, RegistrationStatus.APPROVED);

        int issuedCount = 0;
        String prefix = String.format("BCET-%s-%d-",
                event.getClub() != null ? event.getClub().getCode().toUpperCase() : "IND",
                event.getDateFrom().getYear());
        int nextSeq = resolveNextSequence(prefix);

        for (Registration reg : approvedRegs) {
            Attendance attendance = reg.getAttendance();
            if (attendance == null || !attendance.isPresent()) {
                continue;
            }
            Long studentId = reg.getStudent().getId();
            if (certificateRepository.existsByStudentIdAndEventId(studentId, eventId)) {
                continue;
            }

            String certNo = String.format("%s%04d", prefix, nextSeq++);
            Certificate certificate = Certificate.builder()
                    .student(reg.getStudent())
                    .event(event)
                    .certificateNumber(certNo)
                    .issuedDate(LocalDate.now())
                    .verificationCode(UUID.randomUUID().toString())
                    .build();
            certificateRepository.save(certificate);
            notificationService.notifyUser(
                    reg.getStudent(),
                    "Your certificate (" + certNo + ") for \"" + event.getTitle() + "\" is ready to download!",
                    NotificationType.CERTIFICATE_READY);
            issuedCount++;
        }
        return issuedCount;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CertificateViewDto> getStudentCertificates(Long studentId) {
        return certificateRepository.findByStudentIdOrderByIssuedDateDesc(studentId)
                .stream()
                .map(CertificateViewDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CertificateViewDto> getEventCertificates(Long eventId, Long actorId, boolean isSuperAdmin) {
        Event event = getEvent(eventId);
        enforceClubAccess(event, actorId, isSuperAdmin);
        return certificateRepository.findByEventIdOrderByIssuedDateDesc(eventId)
                .stream()
                .map(CertificateViewDto::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CertificateViewDto getCertificateForDownload(Long certificateId, Long requesterId, boolean isPrivileged) {
        Certificate cert = getValidatedCertificate(certificateId, requesterId, isPrivileged);
        return CertificateViewDto.from(cert);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] generateCertificatePdf(Long certificateId, Long requesterId, boolean isPrivileged) {
        Certificate cert = getValidatedCertificate(certificateId, requesterId, isPrivileged);
        CertificateConfig config = getCertificateConfig();
        return pdfGenerator.generateCertificatePdf(cert, config);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CertificateViewDto> verifyByCertificateNumber(String certificateNumber) {
        if (certificateNumber == null || certificateNumber.isBlank()) {
            return Optional.empty();
        }
        return certificateRepository.findByCertificateNumber(certificateNumber.trim())
                .map(CertificateViewDto::from);
    }

    @Override
    @Transactional(readOnly = true)
    public CertificateConfig getCertificateConfig() {
        return certificateConfigRepository.findAll().stream().findFirst()
                .orElseGet(() -> CertificateConfig.builder()
                        .collegeName("Bengal College of Engineering and Technology (BCET), Durgapur")
                        .principalName("Dr. S. K. Roy")
                        .principalTitle("Principal, BCET Durgapur")
                        .coordinatorName("Prof. A. Banerjee")
                        .coordinatorTitle("Faculty Activity Coordinator")
                        .build());
    }

    @Override
    @Transactional(readOnly = true)
    public CertificateConfigFormDto getCertificateConfigForm() {
        CertificateConfig cfg = getCertificateConfig();
        CertificateConfigFormDto dto = new CertificateConfigFormDto();
        dto.setCollegeName(cfg.getCollegeName());
        dto.setCollegeLogoPath(cfg.getCollegeLogoPath());
        dto.setPrincipalName(cfg.getPrincipalName());
        dto.setPrincipalTitle(cfg.getPrincipalTitle());
        dto.setPrincipalSignaturePath(cfg.getPrincipalSignaturePath());
        dto.setCoordinatorName(cfg.getCoordinatorName());
        dto.setCoordinatorTitle(cfg.getCoordinatorTitle());
        dto.setCoordinatorSignaturePath(cfg.getCoordinatorSignaturePath());
        return dto;
    }

    @Override
    @Transactional
    public CertificateConfig updateCertificateConfig(
            CertificateConfigFormDto form,
            MultipartFile collegeLogo,
            MultipartFile principalSignature,
            MultipartFile coordinatorSignature) {
        CertificateConfig config = certificateConfigRepository.findAll().stream().findFirst()
                .orElseGet(CertificateConfig::new);

        config.setCollegeName(form.getCollegeName().trim());
        config.setPrincipalName(form.getPrincipalName().trim());
        config.setPrincipalTitle(form.getPrincipalTitle() != null ? form.getPrincipalTitle().trim() : null);
        config.setCoordinatorName(form.getCoordinatorName().trim());
        config.setCoordinatorTitle(form.getCoordinatorTitle() != null ? form.getCoordinatorTitle().trim() : null);

        if (collegeLogo != null && !collegeLogo.isEmpty()) {
            config.setCollegeLogoPath(fileStorageService.storeImage(collegeLogo, "certificates"));
        }
        if (principalSignature != null && !principalSignature.isEmpty()) {
            config.setPrincipalSignaturePath(fileStorageService.storeImage(principalSignature, "certificates"));
        }
        if (coordinatorSignature != null && !coordinatorSignature.isEmpty()) {
            config.setCoordinatorSignaturePath(fileStorageService.storeImage(coordinatorSignature, "certificates"));
        }

        return certificateConfigRepository.save(config);
    }

    private Certificate getValidatedCertificate(Long certificateId, Long requesterId, boolean isPrivileged) {
        Certificate cert = certificateRepository.findById(certificateId)
                .orElseThrow(() -> new ResourceNotFoundException("Certificate not found with id: " + certificateId));

        if (!isPrivileged && !cert.getStudent().getId().equals(requesterId)) {
            throw new UnauthorizedAccessException("You are not authorized to download another student's certificate.");
        }
        if (cert.getEvent().getStatus() != EventStatus.COMPLETED || !cert.getEvent().isCertificateEnabled()) {
            throw new BusinessException("Certificate is not eligible for download.");
        }
        return cert;
    }

    private Event getEvent(Long eventId) {
        return eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found with id: " + eventId));
    }

    private void enforceClubAccess(Event event, Long actorId, boolean isSuperAdmin) {
        if (!isSuperAdmin && (event.getClub() == null || !membershipRepository.existsByUserIdAndClubIdAndPosition(
                actorId, event.getClub().getId(), ClubPosition.CLUB_HEAD))) {
            throw new UnauthorizedAccessException("You are only authorized to issue certificates for your own club.");
        }
    }

    private int resolveNextSequence(String prefix) {
        return certificateRepository.findFirstByCertificateNumberStartingWithOrderByCertificateNumberDesc(prefix)
                .map(Certificate::getCertificateNumber)
                .map(last -> {
                    String suffix = last.substring(prefix.length());
                    try {
                        return Integer.parseInt(suffix) + 1;
                    } catch (NumberFormatException ignored) {
                        return 1;
                    }
                })
                .orElse(1);
    }
}
