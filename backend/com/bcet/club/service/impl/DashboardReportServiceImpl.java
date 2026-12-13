package com.bcet.club.service.impl;

import com.bcet.club.dto.*;
import com.bcet.club.entity.*;
import com.bcet.club.exception.ResourceNotFoundException;
import com.bcet.club.repository.*;
import com.bcet.club.service.DashboardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Computes college-wide analytics, Club Head club summaries, and CSV reports.
 */
@Service
@RequiredArgsConstructor
public class DashboardReportServiceImpl implements DashboardReportService {

    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MMM yyyy");

    private final UserRepository userRepository;
    private final ClubRepository clubRepository;
    private final ClubMembershipRepository membershipRepository;
    private final EventRepository eventRepository;
    private final RegistrationRepository registrationRepository;
    private final AttendanceRepository attendanceRepository;
    private final CertificateRepository certificateRepository;

    @Override
    @Transactional(readOnly = true)
    public AdminDashboardDto getAdminDashboard() {
        long totalStudents = userRepository.countByRole(Role.STUDENT);
        long activeStudents = userRepository.countByRoleAndActiveTrue(Role.STUDENT);
        long totalClubs = clubRepository.count();
        long activeClubs = clubRepository.countByActiveTrue();
        long totalEvents = eventRepository.count();
        long completedEvents = eventRepository.countByStatus(EventStatus.COMPLETED);

        long pendingRegs = registrationRepository.countByStatus(RegistrationStatus.PENDING);
        long approvedRegs = registrationRepository.countByStatus(RegistrationStatus.APPROVED);
        long totalRegistrations = pendingRegs + approvedRegs;

        long markedAttendanceCount = attendanceRepository.count();
        long presentCount = attendanceRepository.countByPresentTrue();
        double attendanceRate = markedAttendanceCount > 0
                ? Math.round((presentCount * 1000.0) / markedAttendanceCount) / 10.0
                : 0.0;

        List<Club> clubs = clubRepository.findAllByOrderByNameAsc();
        List<Event> events = eventRepository.findAllByOrderByDateFromDescStartTimeDesc();
        List<Registration> allRegs = registrationRepository.findAllByOrderByRegisteredAtDesc();

        // 1. Events per club
        Map<Long, Long> eventsPerClub = events.stream()
                .filter(e -> e.getClub() != null)
                .collect(Collectors.groupingBy(e -> e.getClub().getId(), Collectors.counting()));
        List<String> clubLabels = new ArrayList<>();
        List<Long> clubData = new ArrayList<>();
        for (Club club : clubs) {
            clubLabels.add(club.getName());
            clubData.add(eventsPerClub.getOrDefault(club.getId(), 0L));
        }

        // 2. Monthly participation (active PENDING/APPROVED registrations grouped chronologically by event month)
        Map<YearMonth, Long> monthlyMap = new TreeMap<>();
        for (Registration reg : allRegs) {
            if (reg.getStatus() == RegistrationStatus.APPROVED || reg.getStatus() == RegistrationStatus.PENDING) {
                YearMonth ym = YearMonth.from(reg.getEvent().getDateFrom());
                monthlyMap.merge(ym, 1L, Long::sum);
            }
        }
        List<String> monthlyLabels = monthlyMap.keySet().stream()
                .map(ym -> ym.format(MONTH_LABEL_FMT))
                .toList();
        List<Long> monthlyData = new ArrayList<>(monthlyMap.values());

        // 3. Department-wise participation across active registrations
        Map<String, Long> deptMap = new TreeMap<>();
        for (Registration reg : allRegs) {
            if (reg.getStatus() == RegistrationStatus.APPROVED || reg.getStatus() == RegistrationStatus.PENDING) {
                Department dept = reg.getStudent().getDepartment();
                String label = dept != null ? dept.name() : "OTHER";
                deptMap.merge(label, 1L, Long::sum);
            }
        }

        return AdminDashboardDto.builder()
                .totalStudents(totalStudents)
                .activeStudents(activeStudents)
                .totalClubs(totalClubs)
                .activeClubs(activeClubs)
                .totalEvents(totalEvents)
                .completedEvents(completedEvents)
                .totalRegistrations(totalRegistrations)
                .totalPresentAttendances(presentCount)
                .attendanceRatePercent(attendanceRate)
                .clubChartLabels(clubLabels)
                .clubChartData(clubData)
                .monthlyChartLabels(monthlyLabels)
                .monthlyChartData(monthlyData)
                .departmentChartLabels(new ArrayList<>(deptMap.keySet()))
                .departmentChartData(new ArrayList<>(deptMap.values()))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public ClubHeadDashboardDto getClubHeadDashboard(Long clubHeadUserId) {
        User clubHead = userRepository.findById(clubHeadUserId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + clubHeadUserId));

        List<Club> managedClubs = membershipRepository.findByUserIdAndPosition(clubHeadUserId, ClubPosition.CLUB_HEAD)
                .stream()
                .map(ClubMembership::getClub)
                .sorted(Comparator.comparing(Club::getName))
                .toList();

        if (managedClubs.isEmpty()) {
            return ClubHeadDashboardDto.builder()
                    .clubHeadName(clubHead.getName())
                    .managedClubs(List.of())
                    .eventRows(List.of())
                    .build();
        }

        Set<Long> clubIds = managedClubs.stream().map(Club::getId).collect(Collectors.toSet());
        List<Event> clubEvents = eventRepository.findByClubIdInOrderByDateFromAscStartTimeAsc(clubIds);
        List<Registration> allRegs = registrationRepository.findAllByOrderByRegisteredAtDesc();
        List<Certificate> allCerts = certificateRepository.findAllByOrderByIssuedDateDesc();

        List<EventReportRowDto> rows = buildEventRows(clubEvents, allRegs, allCerts);
        long totalEvents = clubEvents.size();
        long upcomingEvents = clubEvents.stream().filter(e -> e.getStatus() == EventStatus.UPCOMING).count();
        long completedEvents = clubEvents.stream().filter(e -> e.getStatus() == EventStatus.COMPLETED).count();
        long pendingApprovals = rows.stream().mapToLong(EventReportRowDto::getPendingCount).sum();
        long totalRegs = rows.stream().mapToLong(r -> r.getPendingCount() + r.getApprovedCount()).sum();
        long presentAttendances = rows.stream().mapToLong(EventReportRowDto::getPresentCount).sum();

        return ClubHeadDashboardDto.builder()
                .clubHeadName(clubHead.getName())
                .managedClubs(managedClubs)
                .totalEvents(totalEvents)
                .upcomingEvents(upcomingEvents)
                .completedEvents(completedEvents)
                .totalRegistrations(totalRegs)
                .pendingApprovals(pendingApprovals)
                .presentAttendances(presentAttendances)
                .eventRows(rows)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClubReportRowDto> getClubWiseReport() {
        List<Club> clubs = clubRepository.findAllByOrderByNameAsc();
        List<Event> events = eventRepository.findAllByOrderByDateFromDescStartTimeDesc();
        List<Registration> regs = registrationRepository.findAllByOrderByRegisteredAtDesc();
        List<Certificate> certs = certificateRepository.findAllByOrderByIssuedDateDesc();

        Map<Long, Long> eventCountByClub = events.stream()
                .collect(Collectors.groupingBy(e -> e.getClub().getId(), Collectors.counting()));

        Map<Long, Long> regCountByClub = new HashMap<>();
        Map<Long, Long> presentCountByClub = new HashMap<>();
        for (Registration r : regs) {
            if (r.getStatus() == RegistrationStatus.PENDING || r.getStatus() == RegistrationStatus.APPROVED) {
                regCountByClub.merge(r.getEvent().getClub().getId(), 1L, Long::sum);
            }
            if (r.getAttendance() != null && r.getAttendance().isPresent()) {
                presentCountByClub.merge(r.getEvent().getClub().getId(), 1L, Long::sum);
            }
        }

        Map<Long, Long> certCountByClub = certs.stream()
                .collect(Collectors.groupingBy(c -> c.getEvent().getClub().getId(), Collectors.counting()));

        return clubs.stream().map(club -> ClubReportRowDto.builder()
                .clubId(club.getId())
                .clubName(club.getName())
                .clubCode(club.getCode())
                .active(club.isActive())
                .eventsCount(eventCountByClub.getOrDefault(club.getId(), 0L))
                .registrationsCount(regCountByClub.getOrDefault(club.getId(), 0L))
                .presentCount(presentCountByClub.getOrDefault(club.getId(), 0L))
                .certificatesCount(certCountByClub.getOrDefault(club.getId(), 0L))
                .build()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventReportRowDto> getEventWiseReport() {
        List<Event> events = eventRepository.findAllByOrderByDateFromDescStartTimeDesc();
        List<Registration> regs = registrationRepository.findAllByOrderByRegisteredAtDesc();
        List<Certificate> certs = certificateRepository.findAllByOrderByIssuedDateDesc();
        return buildEventRows(events, regs, certs);
    }

    @Override
    @Transactional(readOnly = true)
    public List<StudentReportRowDto> getStudentParticipationReport() {
        List<User> students = userRepository.findByRoleOrderByNameAsc(Role.STUDENT);
        List<Registration> regs = registrationRepository.findAllByOrderByRegisteredAtDesc();
        List<Certificate> certs = certificateRepository.findAllByOrderByIssuedDateDesc();

        Map<Long, Long> regsByStudent = new HashMap<>();
        Map<Long, Long> attendedByStudent = new HashMap<>();
        for (Registration r : regs) {
            Long sid = r.getStudent().getId();
            if (r.getStatus() == RegistrationStatus.PENDING || r.getStatus() == RegistrationStatus.APPROVED) {
                regsByStudent.merge(sid, 1L, Long::sum);
            }
            if (r.getAttendance() != null && r.getAttendance().isPresent()) {
                attendedByStudent.merge(sid, 1L, Long::sum);
            }
        }

        Map<Long, Long> certsByStudent = certs.stream()
                .collect(Collectors.groupingBy(c -> c.getStudent().getId(), Collectors.counting()));

        return students.stream().map(s -> StudentReportRowDto.builder()
                .studentId(s.getId())
                .name(s.getName())
                .rollNumber(s.getRollNumber())
                .email(s.getEmail())
                .department(s.getDepartment())
                .year(s.getYear())
                .section(s.getSection())
                .active(s.isActive())
                .registrationsCount(regsByStudent.getOrDefault(s.getId(), 0L))
                .attendedCount(attendedByStudent.getOrDefault(s.getId(), 0L))
                .certificatesCount(certsByStudent.getOrDefault(s.getId(), 0L))
                .build()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportClubReportCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Club Name,Code,Status,Total Events,Registrations,Present Attendances,Certificates Issued\n");
        for (ClubReportRowDto row : getClubWiseReport()) {
            sb.append(escapeCsv(row.getClubName())).append(',')
              .append(escapeCsv(row.getClubCode())).append(',')
              .append(row.isActive() ? "Active" : "Inactive").append(',')
              .append(row.getEventsCount()).append(',')
              .append(row.getRegistrationsCount()).append(',')
              .append(row.getPresentCount()).append(',')
              .append(row.getCertificatesCount()).append('\n');
        }
        return sb.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportEventReportCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Event Title,Club,Date,Status,Max Capacity,Pending,Approved,Present,Certificates Issued\n");
        for (EventReportRowDto row : getEventWiseReport()) {
            sb.append(escapeCsv(row.getTitle())).append(',')
              .append(escapeCsv(row.getClubName())).append(',')
              .append(row.getDate()).append(',')
              .append(escapeCsv(row.getStatus().getDisplayName())).append(',')
              .append(row.getMaxCapacity()).append(',')
              .append(row.getPendingCount()).append(',')
              .append(row.getApprovedCount()).append(',')
              .append(row.getPresentCount()).append(',')
              .append(row.getCertificatesCount()).append('\n');
        }
        return sb.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public String exportStudentReportCsv() {
        StringBuilder sb = new StringBuilder();
        sb.append("Student Name,Roll Number,Email,Department,Year,Section,Account Status,Registrations,Events Attended,Certificates Earned\n");
        for (StudentReportRowDto row : getStudentParticipationReport()) {
            sb.append(escapeCsv(row.getName())).append(',')
              .append(escapeCsv(row.getRollNumber())).append(',')
              .append(escapeCsv(row.getEmail())).append(',')
              .append(row.getDepartment() != null ? row.getDepartment().name() : "").append(',')
              .append(row.getYear() != null ? row.getYear() : "").append(',')
              .append(escapeCsv(row.getSection())).append(',')
              .append(row.isActive() ? "Active" : "Inactive").append(',')
              .append(row.getRegistrationsCount()).append(',')
              .append(row.getAttendedCount()).append(',')
              .append(row.getCertificatesCount()).append('\n');
        }
        return sb.toString();
    }

    private List<EventReportRowDto> buildEventRows(
            List<Event> events, List<Registration> allRegs, List<Certificate> allCerts) {
        Map<Long, Long> pendingByEvent = new HashMap<>();
        Map<Long, Long> approvedByEvent = new HashMap<>();
        Map<Long, Long> presentByEvent = new HashMap<>();

        for (Registration r : allRegs) {
            Long eid = r.getEvent().getId();
            if (r.getStatus() == RegistrationStatus.PENDING) {
                pendingByEvent.merge(eid, 1L, Long::sum);
            } else if (r.getStatus() == RegistrationStatus.APPROVED) {
                approvedByEvent.merge(eid, 1L, Long::sum);
            }
            if (r.getAttendance() != null && r.getAttendance().isPresent()) {
                presentByEvent.merge(eid, 1L, Long::sum);
            }
        }

        Map<Long, Long> certsByEvent = allCerts.stream()
                .collect(Collectors.groupingBy(c -> c.getEvent().getId(), Collectors.counting()));

        return events.stream().map(e -> EventReportRowDto.builder()
                .eventId(e.getId())
                .title(e.getTitle())
                .clubName(e.getClub().getName())
                .date(e.getDateFrom())
                .dateTo(e.getDateTo())
                .status(e.getStatus())
                .maxCapacity(e.getMaxCapacity())
                .pendingCount(pendingByEvent.getOrDefault(e.getId(), 0L))
                .approvedCount(approvedByEvent.getOrDefault(e.getId(), 0L))
                .presentCount(presentByEvent.getOrDefault(e.getId(), 0L))
                .certificatesCount(certsByEvent.getOrDefault(e.getId(), 0L))
                .build()).toList();
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean quote = value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r");
        String escaped = value.replace("\"", "\"\"");
        return quote ? "\"" + escaped + "\"" : escaped;
    }
}
