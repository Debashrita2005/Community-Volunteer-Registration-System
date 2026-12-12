package com.bcet.club.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * College-wide analytics view model and Chart.js series for Super Admin dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardDto {

    private long totalStudents;
    private long activeStudents;
    private long totalClubs;
    private long activeClubs;
    private long totalEvents;
    private long completedEvents;
    private long totalRegistrations;
    private long totalPresentAttendances;
    private double attendanceRatePercent;

    private List<String> clubChartLabels;
    private List<Long> clubChartData;

    private List<String> monthlyChartLabels;
    private List<Long> monthlyChartData;

    private List<String> departmentChartLabels;
    private List<Long> departmentChartData;
}
