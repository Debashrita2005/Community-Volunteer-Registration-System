package com.bcet.club;

import com.bcet.club.dto.ClubFormDto;
import com.bcet.club.dto.EventFormDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.ClubService;
import com.bcet.club.service.EventService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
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
class Phase2ClubEventCrudTest {

    @Autowired private ClubService clubService;
    @Autowired private EventService eventService;
    @Autowired private ClubRepository clubRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void clubCrudLogoUploadDeactivationAndClubHeadAssignment() {
        MockMultipartFile validLogo = new MockMultipartFile(
                "logoFile", "logo.png", "image/png", new byte[]{1, 2, 3, 4});

        ClubFormDto clubForm = new ClubFormDto();
        clubForm.setName("BCET Photography Club");
        clubForm.setCode("PHOTO");
        clubForm.setDescription("Campus photography and media club.");
        clubForm.setContactEmail("photo@bcetdgp.ac.in");
        clubForm.setActive(true);

        Club created = clubService.createClub(clubForm, validLogo);
        assertThat(created.getLogoPath()).startsWith("/uploads/clubs/");

        // Reject unsafe SVG upload
        MockMultipartFile svgFile = new MockMultipartFile(
                "logoFile", "xss.svg", "image/svg+xml", "<svg></svg>".getBytes());
        assertThatThrownBy(() -> clubService.updateClub(created.getId(), clubForm, svgFile))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("PNG, JPG, JPEG, and WEBP");

        // Assign & remove Club Head
        User student = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        clubService.assignClubHead(created.getId(), student.getId());
        assertThat(userRepository.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.CLUB_HEAD);
        assertThat(clubService.getClubsManagedBy(student.getId())).extracting(Club::getCode).contains("PHOTO");

        clubService.removeClubHead(created.getId(), student.getId());
        assertThat(userRepository.findById(student.getId()).orElseThrow().getRole()).isEqualTo(Role.STUDENT);

        // Deactivating a club hides its upcoming events from public listing
        Club robo = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow();
        assertThat(eventService.getUpcomingPublicEvents())
                .anyMatch(e -> e.getClubId().equals(robo.getId()));
        clubService.toggleClubActive(robo.getId());
        assertThat(eventService.getUpcomingPublicEvents())
                .noneMatch(e -> e.getClubId().equals(robo.getId()));
    }

    @Test
    void eventCrudPosterUploadOwnershipAndDeleteProtection() {
        User roboHead = userRepository.findByEmail("robonixx.head@bcetdgp.ac.in").orElseThrow();
        User student = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        Club robo = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow();
        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();

        MockMultipartFile poster = new MockMultipartFile(
                "posterFile", "poster.jpg", "image/jpeg", new byte[]{10, 20, 30});

        EventFormDto dto = new EventFormDto();
        dto.setTitle("Arduino Bot Wars");
        dto.setDescription("Build and compete with mini combat bots.");
        dto.setClubId(robo.getId());
        dto.setCategory(EventCategory.COMPETITION);
        dto.setDateFrom(LocalDate.now().plusDays(15));
        dto.setDateTo(LocalDate.now().plusDays(16));
        dto.setStartTime(LocalTime.of(10, 0));
        dto.setEndTime(LocalTime.of(16, 0));
        dto.setVenue("Main Lawn");
        dto.setMaxCapacity(30);
        dto.setRegistrationDeadline(LocalDateTime.now().plusDays(13));

        Event created = eventService.createEvent(dto, poster, roboHead.getId(), false);
        assertThat(created.getPosterPath()).startsWith("/uploads/posters/");

        // Club Head cannot create or edit event for another club (GDG)
        dto.setClubId(gdg.getId());
        assertThatThrownBy(() -> eventService.createEvent(dto, null, roboHead.getId(), false))
                .isInstanceOf(UnauthorizedAccessException.class);

        // Event with registration cannot be deleted
        registrationRepository.save(Registration.builder()
                .student(student)
                .event(created)
                .status(RegistrationStatus.PENDING)
                .build());

        assertThatThrownBy(() -> eventService.deleteEvent(created.getId(), roboHead.getId(), false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Cancel the event instead");
    }

    @Test
    void publicClubPagesRenderSuccessfully() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/clubs")).andExpect(status().isOk());

        Long roboId = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow().getId();
        mockMvc.perform(get("/clubs/" + roboId)).andExpect(status().isOk());
    }
}
