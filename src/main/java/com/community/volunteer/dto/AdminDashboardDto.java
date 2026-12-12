package com.community.volunteer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Aggregated metrics and chart series for the Admin Dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardDto {

    private long totalVolunteers;
    private long activeVolunteers;
    private long totalCoordinators;
    private long totalEvents;
    private long completedEvents;
    private long totalRegistrations;
    private long pendingRegistrations;
    private double totalHoursLogged;

    private List<String> categoryLabels;
    private List<Long> categoryRegistrationCounts;

    private List<String> monthlyLabels;
    private List<Long> monthlyParticipationCounts;

    private List<RegistrationViewDto> recentRegistrations;
}
