package com.community.volunteer.dto;

import com.community.volunteer.entity.Certificate;
import com.community.volunteer.entity.EventCategory;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * View DTO for displaying and rendering a volunteer's participation certificate.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CertificateViewDto {

    private Long id;
    private String certificateNumber;
    private LocalDate issuedDate;
    private Double hours;

    private Long volunteerId;
    private String volunteerName;
    private String volunteerEmail;

    private Long eventId;
    private String eventName;
    private EventCategory eventCategory;
    private LocalDate eventDate;
    private String location;

    public static CertificateViewDto from(Certificate cert) {
        var volunteer = cert.getVolunteer();
        var event = cert.getEvent();
        return CertificateViewDto.builder()
                .id(cert.getId())
                .certificateNumber(cert.getCertificateNumber())
                .issuedDate(cert.getIssuedDate())
                .hours(cert.getHours())
                .volunteerId(volunteer.getId())
                .volunteerName(volunteer.getName())
                .volunteerEmail(volunteer.getEmail())
                .eventId(event.getId())
                .eventName(event.getName())
                .eventCategory(event.getCategory())
                .eventDate(event.getDate())
                .location(event.getLocation())
                .build();
    }
}
