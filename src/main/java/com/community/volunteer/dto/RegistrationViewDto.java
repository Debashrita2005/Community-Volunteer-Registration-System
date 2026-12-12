package com.community.volunteer.dto;

import com.community.volunteer.entity.EventCategory;
import com.community.volunteer.entity.EventStatus;
import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.RegistrationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Projection for displaying registration details without lazy-loading issues.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationViewDto {

    private Long id;
    private Long eventId;
    private String eventName;
    private EventCategory eventCategory;
    private LocalDate eventDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String location;
    private EventStatus eventStatus;
    private Double durationHours;

    private Long volunteerId;
    private String volunteerName;
    private String volunteerEmail;

    private RegistrationStatus status;
    private LocalDateTime registeredAt;
    private boolean cancellable;

    private Boolean attendancePresent;
    private Double hoursCompleted;

    public static RegistrationViewDto from(Registration reg) {
        var event = reg.getEvent();
        var volunteer = reg.getVolunteer();
        var attendance = reg.getAttendance();

        boolean isBeforeEvent = LocalDateTime.of(event.getDate(), event.getStartTime())
                .isAfter(LocalDateTime.now());
        boolean canCancel = (reg.getStatus() == RegistrationStatus.PENDING
                || reg.getStatus() == RegistrationStatus.APPROVED)
                && event.getStatus() == EventStatus.UPCOMING
                && isBeforeEvent;

        return RegistrationViewDto.builder()
                .id(reg.getId())
                .eventId(event.getId())
                .eventName(event.getName())
                .eventCategory(event.getCategory())
                .eventDate(event.getDate())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .location(event.getLocation())
                .eventStatus(event.getStatus())
                .durationHours(event.getDurationHours())
                .volunteerId(volunteer.getId())
                .volunteerName(volunteer.getName())
                .volunteerEmail(volunteer.getEmail())
                .status(reg.getStatus())
                .registeredAt(reg.getRegisteredAt())
                .cancellable(canCancel)
                .attendancePresent(attendance != null ? attendance.isPresent() : null)
                .hoursCompleted(attendance != null ? attendance.getHoursCompleted() : null)
                .build();
    }
}
