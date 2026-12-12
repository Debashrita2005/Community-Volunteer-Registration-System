package com.community.volunteer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Aggregated view model for the Volunteer Dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VolunteerDashboardDto {

    private String volunteerName;
    private String volunteerEmail;
    private String volunteerPhone;
    private String volunteerAddress;
    private LocalDateTime memberSince;

    private double totalHours;
    private long upcomingCount;
    private long completedCount;

    private List<RegistrationViewDto> upcomingRegistrations;
    private List<RegistrationViewDto> completedOrPastRegistrations;
    private List<AttendanceViewDto> attendanceRecords;
}
