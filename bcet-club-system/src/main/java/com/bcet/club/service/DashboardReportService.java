package com.bcet.club.service;

import com.bcet.club.dto.*;

import java.util.List;

/**
 * Service contract for Super Admin & Club Head dashboards, participation analytics, and CSV reports.
 */
public interface DashboardReportService {

    AdminDashboardDto getAdminDashboard();

    ClubHeadDashboardDto getClubHeadDashboard(Long clubHeadUserId);

    List<ClubReportRowDto> getClubWiseReport();

    List<EventReportRowDto> getEventWiseReport();

    List<StudentReportRowDto> getStudentParticipationReport();

    String exportClubReportCsv();

    String exportEventReportCsv();

    String exportStudentReportCsv();
}
