package com.bcet.club.service;

import com.bcet.club.dto.CertificateConfigFormDto;
import com.bcet.club.dto.CertificateViewDto;
import com.bcet.club.entity.CertificateConfig;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

/**
 * Service contract for certificate eligibility, issuance, PDF generation,
 * public QR verification, and Super Admin certificate configuration.
 */
public interface CertificateService {

    int publishCertificatesForEvent(Long eventId, Long actorId, boolean isSuperAdmin);

    List<CertificateViewDto> getStudentCertificates(Long studentId);

    List<CertificateViewDto> getEventCertificates(Long eventId, Long actorId, boolean isSuperAdmin);

    CertificateViewDto getCertificateForDownload(Long certificateId, Long requesterId, boolean isPrivileged);

    byte[] generateCertificatePdf(Long certificateId, Long requesterId, boolean isPrivileged);

    Optional<CertificateViewDto> verifyByCertificateNumber(String certificateNumber);

    CertificateConfig getCertificateConfig();

    CertificateConfigFormDto getCertificateConfigForm();

    CertificateConfig updateCertificateConfig(
            CertificateConfigFormDto form,
            MultipartFile collegeLogo,
            MultipartFile principalSignature,
            MultipartFile coordinatorSignature);
}
