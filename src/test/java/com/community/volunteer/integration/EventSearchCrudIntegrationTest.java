package com.community.volunteer.integration;

import com.community.volunteer.dto.EventFormDto;
import com.community.volunteer.dto.EventSearchCriteria;
import com.community.volunteer.dto.EventSummaryDto;
import com.community.volunteer.entity.*;
import com.community.volunteer.exception.BusinessException;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.community.volunteer.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class EventSearchCrudIntegrationTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RegistrationRepository registrationRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createUpdateCancelAndDeleteEventRules() {
        User coordinator = userRepository.findByEmail("coordinator@example.com").orElseThrow();
        User volunteer = userRepository.findByEmail("volunteer1@example.com").orElseThrow();

        EventFormDto form = new EventFormDto();
        form.setName("Neighborhood Park Cleanup");
        form.setDescription("Clean trails and sort recyclables.");
        form.setCategory(EventCategory.CLEANLINESS);
        form.setDate(LocalDate.now().plusDays(12));
        form.setStartTime(LocalTime.of(9, 0));
        form.setEndTime(LocalTime.of(12, 0));
        form.setLocation("Central Park");
        form.setMaxCapacity(20);
        form.setDurationHours(3.0);
        form.setCoordinatorId(coordinator.getId());
        form.setStatus(EventStatus.UPCOMING);

        Event created = eventService.createEvent(form);
        assertThat(created.getId()).isNotNull();
        assertThat(created.getCoordinator().getId()).isEqualTo(coordinator.getId());

        // Update event
        form.setName("Central Park Mega Cleanup");
        Event updated = eventService.updateEvent(created.getId(), form);
        assertThat(updated.getName()).isEqualTo("Central Park Mega Cleanup");

        // Add a registration -> delete must be blocked
        registrationRepository.save(Registration.builder()
                .volunteer(volunteer)
                .event(updated)
                .status(RegistrationStatus.PENDING)
                .build());

        assertThatThrownBy(() -> eventService.deleteEvent(updated.getId()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cancel it instead");

        // Cancel works cleanly
        eventService.cancelEvent(updated.getId());
        assertThat(eventService.getEventById(updated.getId()).getStatus()).isEqualTo(EventStatus.CANCELLED);
    }

    @Test
    void searchFiltersByKeywordCategoryDateAndAvailability() {
        EventSearchCriteria criteria = new EventSearchCriteria();
        criteria.setKeyword("Tree");
        criteria.setCategory(EventCategory.TREE_PLANTATION);
        criteria.setAvailableOnly(true);

        Page<EventSummaryDto> result = eventService.searchEvents(criteria, PageRequest.of(0, 6));
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent().get(0).getName()).contains("Riverside Tree Plantation");
        assertThat(result.getContent().get(0).getAvailableSlots()).isEqualTo(40);
    }

    @Test
    void publicEventsEndpointsRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/events"))
                .andExpect(status().isOk());

        Page<EventSummaryDto> page = eventService.searchEvents(new EventSearchCriteria(), PageRequest.of(0, 1));
        Long firstId = page.getContent().get(0).getId();

        mockMvc.perform(get("/events/" + firstId))
                .andExpect(status().isOk());
    }
}
