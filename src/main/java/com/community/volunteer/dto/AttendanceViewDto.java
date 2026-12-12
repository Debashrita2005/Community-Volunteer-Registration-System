package com.community.volunteer.dto;

import com.community.volunteer.entity.Attendance;
import com.community.volunteer.entity.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Projection for displaying volunteer attendance records.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceViewDto {

    private Long id;
    private Long eventId;
    private String eventName;
    private LocalDate eventDate;
    private EventStatus eventStatus;
    private boolean present;
    private Double hoursCompleted;
    private String markedByName;
    private LocalDateTime markedAt;

    public static AttendanceViewDto from(Attendance attendance) {
        var reg = attendance.getRegistration();
        var event = reg.getEvent();
        return AttendanceViewDto.builder()
                .id(attendance.getId())
                .eventId(event.getId())
                .eventName(event.getName())
                .eventDate(event.getDate())
                .eventStatus(event.getStatus())
                .present(attendance.isPresent())
                .hoursCompleted(attendance.getHoursCompleted())
                .markedByName(attendance.getMarkedBy().getName())
                .markedAt(attendance.getMarkedAt())
                .build();
    }
}
