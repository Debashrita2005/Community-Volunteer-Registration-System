package com.bcet.club;

import com.bcet.club.dto.EventFormDto;
import com.bcet.club.dto.EventSearchCriteria;
import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.ClubRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.EventService;
import com.bcet.club.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase3DiscoveryRegistrationTest {

    @Autowired private EventService eventService;
    @Autowired private RegistrationService registrationService;
    @Autowired private ClubRepository clubRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void searchFiltersByClubCategoryAndAvailabilityWithPagination() {
        Club robo = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow();
        EventSearchCriteria criteria = new EventSearchCriteria();
        criteria.setClubId(robo.getId());
        criteria.setCategory(EventCategory.WORKSHOP);
        criteria.setAvailableOnly(true);

        Page<EventSummaryDto> page = eventService.searchPublicEvents(criteria, PageRequest.of(0, 5));
        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getTitle()).contains("RoboSprint");
    }

    @Test
    void registrationEnforcesAutoApproveCapacityDuplicatesDeadlineAndOwnership() {
        User admin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElseThrow();
        User s1 = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        User s2 = userRepository.findByEmail("student2@bcetdgp.ac.in").orElseThrow();
        Club cyber = clubRepository.findByCodeIgnoreCase("CYBER").orElseThrow();

        // Auto-approve capacity-1 event
        EventFormDto dto = new EventFormDto();
        dto.setTitle("CTF Bootcamp");
        dto.setDescription("Hands-on web exploitation");
        dto.setClubId(cyber.getId());
        dto.setCategory(EventCategory.WORKSHOP);
        dto.setDateFrom(LocalDate.now().plusDays(10));
        dto.setDateTo(LocalDate.now().plusDays(10));
        dto.setStartTime(LocalTime.of(10, 0));
        dto.setEndTime(LocalTime.of(13, 0));
        dto.setVenue("Lab 3");
        dto.setMaxCapacity(1);
        dto.setRegistrationDeadline(LocalDateTime.now().plusDays(9));
        dto.setAutoApprove(true);

        Event openEvent = eventService.createEvent(dto, null, admin.getId(), true);

        Registration reg1 = registrationService.registerStudentForEvent(s1.getId(), openEvent.getId());
        assertThat(reg1.getStatus()).isEqualTo(RegistrationStatus.APPROVED);

        // Duplicate blocked
        assertThatThrownBy(() -> registrationService.registerStudentForEvent(s1.getId(), openEvent.getId()))
                .isInstanceOf(DuplicateResourceException.class);

        // Full capacity blocked
        assertThatThrownBy(() -> registrationService.registerStudentForEvent(s2.getId(), openEvent.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("maximum capacity");

        // IDOR cancel blocked
        assertThatThrownBy(() -> registrationService.cancelRegistration(s2.getId(), reg1.getId()))
                .isInstanceOf(UnauthorizedAccessException.class);

        // Expired deadline blocked
        EventFormDto expiredDto = new EventFormDto();
        expiredDto.setTitle("Closed Deadline Event");
        expiredDto.setDescription("Deadline passed");
        expiredDto.setClubId(cyber.getId());
        expiredDto.setCategory(EventCategory.SEMINAR);
        expiredDto.setDateFrom(LocalDate.now().plusDays(5));
        expiredDto.setDateTo(LocalDate.now().plusDays(5));
        expiredDto.setStartTime(LocalTime.of(14, 0));
        expiredDto.setEndTime(LocalTime.of(16, 0));
        expiredDto.setVenue("Auditorium");
        expiredDto.setMaxCapacity(50);
        expiredDto.setRegistrationDeadline(LocalDateTime.now().minusHours(1));
        Event closedDeadline = eventService.createEvent(expiredDto, null, admin.getId(), true);

        assertThatThrownBy(() -> registrationService.registerStudentForEvent(s1.getId(), closedDeadline.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("deadline");
    }

    @Test
    @WithUserDetails("student1@bcetdgp.ac.in")
    void discoveryAndStudentDashboardEndpointsRender() throws Exception {
        mockMvc.perform(get("/events")).andExpect(status().isOk());
        mockMvc.perform(get("/student/dashboard")).andExpect(status().isOk());
    }
}
