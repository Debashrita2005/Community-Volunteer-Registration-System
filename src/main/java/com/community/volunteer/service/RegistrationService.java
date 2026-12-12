package com.community.volunteer.service;

import com.community.volunteer.dto.RegistrationViewDto;
import com.community.volunteer.dto.VolunteerDashboardDto;
import com.community.volunteer.entity.Registration;

import java.util.Optional;

/**
 * Service interface for volunteer event registration, cancellation, and dashboard data.
 */
public interface RegistrationService {

    Registration registerForEvent(Long volunteerId, Long eventId);

    void cancelRegistration(Long volunteerId, Long registrationId);

    Optional<RegistrationViewDto> findVolunteerRegistrationForEvent(Long volunteerId, Long eventId);

    VolunteerDashboardDto getVolunteerDashboard(Long volunteerId);
}
