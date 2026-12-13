package com.bcet.club.dto;

import com.bcet.club.entity.Certificate;
import com.bcet.club.entity.Department;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Read-only view DTO for student certificate listings and public QR verification.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CertificateViewDto {

    private Long id;
    private String certificateNumber;
    private String verificationCode;
    private LocalDate issuedDate;

    private Long studentId;
    private String studentName;
    private String rollNumber;
    private Department department;
    private Integer year;

    private Long eventId;
    private String eventTitle;
    private LocalDate eventDate;
    private String venue;
    private String clubName;
    private String clubCode;

    public static CertificateViewDto from(Certificate cert) {
        return CertificateViewDto.builder()
                .id(cert.getId())
                .certificateNumber(cert.getCertificateNumber())
                .verificationCode(cert.getVerificationCode())
                .issuedDate(cert.getIssuedDate())
                .studentId(cert.getStudent().getId())
                .studentName(cert.getStudent().getName())
                .rollNumber(cert.getStudent().getRollNumber())
                .department(cert.getStudent().getDepartment())
                .year(cert.getStudent().getYear())
                .eventId(cert.getEvent().getId())
                .eventTitle(cert.getEvent().getTitle())
                .eventDate(cert.getEvent().getDateFrom())
                .venue(cert.getEvent().getVenue())
                .clubName(cert.getEvent().getClub() != null ? cert.getEvent().getClub().getName() : "BCET Campus Event")
                .clubCode(cert.getEvent().getClub() != null ? cert.getEvent().getClub().getCode() : "BCET")
                .build();
    }
}
