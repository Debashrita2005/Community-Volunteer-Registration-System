package com.community.volunteer.service;

import com.community.volunteer.dto.*;

import java.util.List;

/**
 * Service interface for coordinator operations scoped strictly to assigned events.
 */
public interface CoordinatorService {

    List<EventSummaryDto> getAssignedEvents(Long coordinatorId);

    EventSummaryDto getAssignedEventDetail(Long coordinatorId, Long eventId);

    CoordinatorEventUpdateDto getEventUpdateForm(Long coordinatorId, Long eventId);

    List<RegistrationViewDto> getRegistrationsForAssignedEvent(Long coordinatorId, Long eventId);

    AttendanceBatchForm buildAttendanceForm(Long coordinatorId, Long eventId);

    void updateAssignedEvent(Long coordinatorId, Long eventId, CoordinatorEventUpdateDto dto);

    void completeEvent(Long coordinatorId, Long eventId);

    void markAttendance(Long coordinatorId, Long eventId, Long registrationId, boolean present, Double hoursCompleted);

    void saveBatchAttendance(Long coordinatorId, Long eventId, AttendanceBatchForm form);
}
