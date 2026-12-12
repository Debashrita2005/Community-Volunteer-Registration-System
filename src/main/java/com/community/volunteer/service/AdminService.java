package com.community.volunteer.service;

import com.community.volunteer.dto.*;
import com.community.volunteer.entity.RegistrationStatus;
import com.community.volunteer.entity.Role;
import com.community.volunteer.entity.User;

import java.util.List;

/**
 * Service interface for Admin dashboard analytics, user/registration management, and CSV reports.
 */
public interface AdminService {

    AdminDashboardDto getDashboardStats();

    List<User> listUsers(Role role);

    User createCoordinator(CoordinatorCreateRequest request);

    void toggleUserActive(Long userId, Long currentAdminId);

    List<RegistrationViewDto> listRegistrations(RegistrationStatus status);

    void approveRegistration(Long registrationId);

    void rejectRegistration(Long registrationId);

    List<VolunteerReportRowDto> getVolunteerParticipationReport();

    List<EventReportRowDto> getEventWiseReport();

    String exportVolunteerReportCsv();

    String exportEventReportCsv();
}
