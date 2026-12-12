package com.bcet.club.dto;

import com.bcet.club.entity.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * View projection for a student's event registration and attendance status.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistrationViewDto {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private Long id;
    private Long eventId;
    private String eventTitle;
    private Long clubId;
    private String clubName;
    private String clubCode;
    private EventCategory category;
    private LocalDate eventDate;
    private LocalDate eventDateFrom;
    private LocalDate eventDateTo;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue;
    private EventStatus eventStatus;
    private boolean certificateEnabled;

    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String studentPhone;
    private String studentRollNumber;
    private Department studentDepartment;
    private Integer studentYear;

    private RegistrationStatus status;
    private LocalDateTime registeredAt;
    private boolean cancellable;
    private Boolean attendancePresent;

    public String getFormattedEventDates() {
        if (eventDateFrom == null) {
            return "";
        }
        if (eventDateTo == null || eventDateFrom.equals(eventDateTo)) {
            return eventDateFrom.format(SHORT_DATE);
        }
        return eventDateFrom.format(SHORT_DATE) + " - " + eventDateTo.format(SHORT_DATE);
    }

    public String getAttendanceLabel() {
        if (attendancePresent == null) {
            return "Not marked";
        }
        return attendancePresent ? "Present" : "Absent";
    }

    public static RegistrationViewDto from(Registration reg) {
        Event event = reg.getEvent();
        Club club = event.getClub();
        User student = reg.getStudent();
        Attendance attendance = reg.getAttendance();

        boolean beforeStart = LocalDateTime.of(event.getDateFrom(), event.getStartTime())
                .isAfter(LocalDateTime.now());
        boolean canCancel = (reg.getStatus() == RegistrationStatus.PENDING
                || reg.getStatus() == RegistrationStatus.APPROVED)
                && event.getStatus() == EventStatus.UPCOMING
                && beforeStart;

        return RegistrationViewDto.builder()
                .id(reg.getId())
                .eventId(event.getId())
                .eventTitle(event.getTitle())
                .clubId(club != null ? club.getId() : null)
                .clubName(club != null ? club.getName() : "Independent Campus Event")
                .clubCode(club != null ? club.getCode() : "BCET")
                .category(event.getCategory())
                .eventDate(event.getDateFrom())
                .eventDateFrom(event.getDateFrom())
                .eventDateTo(event.getDateTo())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .venue(event.getVenue())
                .eventStatus(event.getStatus())
                .certificateEnabled(event.isCertificateEnabled())
                .studentId(student.getId())
                .studentName(student.getName())
                .studentEmail(student.getEmail())
                .studentPhone(student.getPhone())
                .studentRollNumber(student.getRollNumber())
                .studentDepartment(student.getDepartment())
                .studentYear(student.getYear())
                .status(reg.getStatus())
                .registeredAt(reg.getRegisteredAt())
                .cancellable(canCancel)
                .attendancePresent(attendance != null ? attendance.isPresent() : null)
                .build();
    }
}
