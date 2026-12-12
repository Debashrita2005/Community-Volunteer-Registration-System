package com.bcet.club.service;

import com.bcet.club.dto.RegistrationViewDto;
import com.bcet.club.dto.StudentDashboardDto;
import com.bcet.club.entity.Registration;

import java.util.Optional;

/**
 * Service interface for student event registration, cancellation, and student dashboard data.
 */
public interface RegistrationService {

    Registration registerStudentForEvent(Long studentId, Long eventId);

    void cancelRegistration(Long studentId, Long registrationId);

    Optional<RegistrationViewDto> findStudentRegistration(Long studentId, Long eventId);

    StudentDashboardDto getStudentDashboard(Long studentId);
}
