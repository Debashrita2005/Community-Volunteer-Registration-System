package com.community.volunteer.service.impl;

import com.community.volunteer.dto.*;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.exception.DuplicateResourceException;
import com.community.volunteer.exception.ResourceNotFoundException;
import com.community.volunteer.repository.AttendanceRepository;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.AdminService;
import com.community.volunteer.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Implementation of AdminService providing dashboard metrics, user & registration management,
 * and participation/event-wise CSV reporting.
 */
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private static final List<RegistrationStatus> ACTIVE_STATUSES =
            List.of(RegistrationStatus.PENDING, RegistrationStatus.APPROVED);
    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MMM yyyy");

    private final UserRepository userRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final PasswordEncoder passwordEncoder;
    private final NotificationService notificationService;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getDashboardStats() {
        long totalVolunteers = userRepository.countByRole(Role.VOLUNTEER);
        long activeVolunteers = userRepository.countByRoleAndActiveTrue(Role.VOLUNTEER);
        long totalCoordinators = userRepository.countByRole(Role.COORDINATOR);
        long totalEvents = eventRepository.count();
        long completedEvents = eventRepository.countByStatus(EventStatus.COMPLETED);
        long totalRegistrations = registrationRepository.count();
        long pendingRegistrations = registrationRepository.countByStatus(RegistrationStatus.PENDING);
        Double allHours = attendanceRepository.sumAllCompletedHours();

        List<Registration> allRegs = registrationRepository.findAllByOrderByRegisteredAtDesc();

        // Registrations per category (excluding cancelled)
        Map<EventCategory, Long> categoryMap = new EnumMap<>(EventCategory.class);
        for (EventCategory cat : EventCategory.values()) {
            categoryMap.put(cat, 0L);
        }
        for (Registration reg : allRegs) {
            if (reg.getStatus() != RegistrationStatus.CANCELLED) {
                EventCategory cat = reg.getEvent().getCategory();
                categoryMap.put(cat, categoryMap.getOrDefault(cat, 0L) + 1L);
            }
        }

        List<String> categoryLabels = Arrays.stream(EventCategory.values())
                .map(EventCategory::getDisplayName)
                .toList();
        List<Long> categoryCounts = Arrays.stream(EventCategory.values())
                .map(categoryMap::get)
                .toList();

        // Monthly participation across a 6-month window centered around current month
        YearMonth startMonth = YearMonth.now().minusMonths(3);
        List<YearMonth> months = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            months.add(startMonth.plusMonths(i));
        }

        Map<YearMonth, Long> monthlyMap = new LinkedHashMap<>();
        for (YearMonth ym : months) {
            monthlyMap.put(ym, 0L);
        }
        for (Registration reg : allRegs) {
            if (reg.getStatus() == RegistrationStatus.APPROVED || reg.getStatus() == RegistrationStatus.PENDING) {
                YearMonth ym = YearMonth.from(reg.getEvent().getDate());
                if (monthlyMap.containsKey(ym)) {
                    monthlyMap.put(ym, monthlyMap.get(ym) + 1L);
                }
            }
        }

        List<String> monthlyLabels = months.stream().map(ym -> ym.format(MONTH_LABEL_FMT)).toList();
        List<Long> monthlyCounts = months.stream().map(monthlyMap::get).toList();

        List<RegistrationViewDto> recent = allRegs.stream()
                .limit(5)
                .map(RegistrationViewDto::from)
                .toList();

        return AdminDashboardDto.builder()
                .totalVolunteers(totalVolunteers)
                .activeVolunteers(activeVolunteers)
                .totalCoordinators(totalCoordinators)
                .totalEvents(totalEvents)
                .completedEvents(completedEvents)
                .totalRegistrations(totalRegistrations)
                .pendingRegistrations(pendingRegistrations)
                .totalHoursLogged(allHours != null ? allHours : 0.0)
                .categoryLabels(categoryLabels)
                .categoryRegistrationCounts(categoryCounts)
                .monthlyLabels(monthlyLabels)
                .monthlyParticipationCounts(monthlyCounts)
                .recentRegistrations(recent)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<User> listUsers(Role role) {
        if (role != null) {
            return userRepository.findByRoleOrderByNameAsc(role);
        }
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "role", "name"));
    }

    @Override
    @Transactional
    public User createCoordinator(CoordinatorCreateRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        User coordinator = User.builder()
                .name(request.getName().trim())
                .email(normalizedEmail)
                .phone(request.getPhone().trim())
                .address(request.getAddress().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .role(Role.COORDINATOR)
                .active(true)
                .build();

        return userRepository.save(coordinator);
    }

    @Override
    @Transactional
    public void toggleUserActive(Long userId, Long currentAdminId) {
        if (userId.equals(currentAdminId)) {
            throw new BusinessException("You cannot deactivate your own administrator account.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));
        user.setActive(!user.isActive());
        userRepository.save(user);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RegistrationViewDto> listRegistrations(RegistrationStatus status) {
        List<Registration> registrations = (status != null)
                ? registrationRepository.findByStatusOrderByRegisteredAtDesc(status)
                : registrationRepository.findAllByOrderByRegisteredAtDesc();
        return registrations.stream()
                .map(RegistrationViewDto::from)
                .toList();
    }

    @Override
    @Transactional
    public void approveRegistration(Long registrationId) {
        Registration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found with id: " + registrationId));

        if (reg.getStatus() == RegistrationStatus.CANCELLED) {
            throw new BusinessException("Cancelled registrations cannot be approved.");
        }
        if (reg.getEvent().getStatus() == EventStatus.CANCELLED) {
            throw new BusinessException("Cannot approve registration for a cancelled event.");
        }
        if (reg.getEvent().getStatus() == EventStatus.COMPLETED) {
            throw new BusinessException("Cannot approve registration for an already completed event.");
        }

        // If transitioning from REJECTED back to APPROVED, verify capacity
        if (reg.getStatus() == RegistrationStatus.REJECTED) {
            long activeCount = registrationRepository.countByEventIdAndStatusIn(
                    reg.getEvent().getId(), ACTIVE_STATUSES);
            if (activeCount >= reg.getEvent().getMaxCapacity()) {
                throw new BusinessException("Event has already reached maximum capacity.");
            }
        }

        reg.setStatus(RegistrationStatus.APPROVED);
        registrationRepository.save(reg);
        notificationService.notifyUser(
                reg.getVolunteer(),
                String.format("Great news! Your registration for '%s' on %s has been approved.",
                        reg.getEvent().getName(), reg.getEvent().getDate()),
                NotificationType.REGISTRATION_APPROVED,
                "Registration Approved: " + reg.getEvent().getName());
    }

    @Override
    @Transactional
    public void rejectRegistration(Long registrationId) {
        Registration reg = registrationRepository.findById(registrationId)
                .orElseThrow(() -> new ResourceNotFoundException("Registration not found with id: " + registrationId));

        if (reg.getStatus() == RegistrationStatus.CANCELLED) {
            throw new BusinessException("Cancelled registrations cannot be rejected.");
        }
        reg.setStatus(RegistrationStatus.REJECTED);
        registrationRepository.save(reg);
        notificationService.notifyUser(
                reg.getVolunteer(),
                String.format("Your registration for '%s' on %s was not approved.",
                        reg.getEvent().getName(), reg.getEvent().getDate()),
                NotificationType.REGISTRATION_REJECTED,
                "Registration Update: " + reg.getEvent().getName());
    }

    @Override
    @Transactional(readOnly = true)
    public List<VolunteerReportRowDto> getVolunteerParticipationReport() {
        List<User> volunteers = userRepository.findByRoleOrderByNameAsc(Role.VOLUNTEER);
        List<Registration> allRegs = registrationRepository.findAllByOrderByRegisteredAtDesc();

        Map<Long, List<Registration>> regsByVolunteer = allRegs.stream()
                .collect(Collectors.groupingBy(r -> r.getVolunteer().getId()));

        List<VolunteerReportRowDto> rows = new ArrayList<>();
        for (User vol : volunteers) {
            List<Registration> volRegs = regsByVolunteer.getOrDefault(vol.getId(), List.of());
            long totalRegs = volRegs.size();
            long approvedRegs = volRegs.stream()
                    .filter(r -> r.getStatus() == RegistrationStatus.APPROVED)
                    .count();
            long attended = volRegs.stream()
                    .filter(r -> r.getAttendance() != null
                            && r.getAttendance().isPresent()
                            && r.getEvent().getStatus() == EventStatus.COMPLETED)
                    .count();
            double hours = volRegs.stream()
                    .filter(r -> r.getAttendance() != null
                            && r.getAttendance().isPresent()
                            && r.getEvent().getStatus() == EventStatus.COMPLETED)
                    .mapToDouble(r -> r.getAttendance().getHoursCompleted())
                    .sum();

            rows.add(VolunteerReportRowDto.builder()
                    .volunteerId(vol.getId())
                    .name(vol.getName())
                    .email(vol.getEmail())
                    .phone(vol.getPhone())
                    .active(vol.isActive())
                    .totalRegistrations(totalRegs)
                    .approvedRegistrations(approvedRegs)
                    .attendedEvents(attended)
                    .totalVerifiedHours(hours)
                    .build());
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventReportRowDto> getEventWiseReport() {
        List<Event> events = eventRepository.findAll(Sort.by(Sort.Direction.DESC, "date", "startTime"));
        List<Registration> allRegs = registrationRepository.findAllByOrderByRegisteredAtDesc();

        Map<Long, List<Registration>> regsByEvent = allRegs.stream()
                .collect(Collectors.groupingBy(r -> r.getEvent().getId()));

        List<EventReportRowDto> rows = new ArrayList<>();
        for (Event ev : events) {
            List<Registration> evRegs = regsByEvent.getOrDefault(ev.getId(), List.of());
            long totalRegs = evRegs.size();
            long approvedRegs = evRegs.stream()
                    .filter(r -> r.getStatus() == RegistrationStatus.APPROVED)
                    .count();
            long presentCount = evRegs.stream()
                    .filter(r -> r.getAttendance() != null && r.getAttendance().isPresent())
                    .count();
            double totalHours = evRegs.stream()
                    .filter(r -> r.getAttendance() != null
                            && r.getAttendance().isPresent()
                            && ev.getStatus() == EventStatus.COMPLETED)
                    .mapToDouble(r -> r.getAttendance().getHoursCompleted())
                    .sum();

            rows.add(EventReportRowDto.builder()
                    .eventId(ev.getId())
                    .name(ev.getName())
                    .category(ev.getCategory())
                    .date(ev.getDate())
                    .status(ev.getStatus())
                    .coordinatorName(ev.getCoordinator() != null ? ev.getCoordinator().getName() : "Unassigned")
                    .maxCapacity(ev.getMaxCapacity())
                    .totalRegistrations(totalRegs)
                    .approvedRegistrations(approvedRegs)
                    .presentCount(presentCount)
                    .totalHoursLogged(totalHours)
                    .build());
        }
        return rows;
    }

    @Override
    @Transactional(readOnly = true)
    public String exportVolunteerReportCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Volunteer ID,Name,Email,Phone,Status,Total Registrations,Approved,Attended Events,Verified Hours\n");
        for (VolunteerReportRowDto row : getVolunteerParticipationReport()) {
            sb.append(row.getVolunteerId()).append(',')
              .append(escapeCsv(row.getName())).append(',')
              .append(escapeCsv(row.getEmail())).append(',')
              .append(escapeCsv(row.getPhone())).append(',')
              .append(row.isActive() ? "Active" : "Inactive").append(',')
              .append(row.getTotalRegistrations()).append(',')
              .append(row.getApprovedRegistrations()).append(',')
              .append(row.getAttendedEvents()).append(',')
              .append(row.getTotalVerifiedHours()).append('\n');
        }
        return sb.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportEventReportCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Event ID,Name,Category,Date,Status,Coordinator,Max Capacity,Total Registrations,Approved,Present,Total Hours\n");
        for (EventReportRowDto row : getEventWiseReport()) {
            sb.append(row.getEventId()).append(',')
              .append(escapeCsv(row.getName())).append(',')
              .append(escapeCsv(row.getCategory().getDisplayName())).append(',')
              .append(row.getDate()).append(',')
              .append(escapeCsv(row.getStatus().getDisplayName())).append(',')
              .append(escapeCsv(row.getCoordinatorName())).append(',')
              .append(row.getMaxCapacity()).append(',')
              .append(row.getTotalRegistrations()).append(',')
              .append(row.getApprovedRegistrations()).append(',')
              .append(row.getPresentCount()).append(',')
              .append(row.getTotalHoursLogged()).append('\n');
        }
        return sb.toString();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return needsQuotes ? "\"" + escaped + "\"" : escaped;
    }
}
