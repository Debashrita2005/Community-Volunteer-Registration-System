package com.bcet.club.dto;

import com.bcet.club.entity.Club;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * View model for a Club Head's managed clubs, event operations summary, and participation counts.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClubHeadDashboardDto {

    private String clubHeadName;
    private List<Club> managedClubs;
    private long totalEvents;
    private long upcomingEvents;
    private long completedEvents;
    private long totalRegistrations;
    private long pendingApprovals;
    private long presentAttendances;
    private List<EventReportRowDto> eventRows;
}
