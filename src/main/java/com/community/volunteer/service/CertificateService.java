package com.community.volunteer.service;

import com.community.volunteer.dto.CertificateViewDto;
import com.community.volunteer.entity.Registration;

import java.util.List;

/**
 * Service interface for issuing, viewing, and generating PDF certificates.
 */
public interface CertificateService {

    void issueCertificateIfEligible(Registration registration);

    void syncCertificateForRegistration(Registration registration);

    void issueCertificatesForCompletedEvent(Long eventId);

    List<CertificateViewDto> getVolunteerCertificates(Long volunteerId);

    CertificateViewDto getCertificateForVolunteer(Long volunteerId, Long certificateId);

    byte[] generateCertificatePdf(Long volunteerId, Long certificateId);
}
