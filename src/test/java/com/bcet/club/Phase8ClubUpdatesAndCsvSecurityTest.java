package com.bcet.club;

import com.bcet.club.dto.EventFormDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.repository.ClubRepository;
import com.bcet.club.repository.EventRepository;
import com.bcet.club.repository.RegistrationRepository;
import com.bcet.club.repository.UserRepository;
import com.bcet.club.service.EventService;
import com.bcet.club.util.CsvExportHelper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase8ClubUpdatesAndCsvSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ClubRepository clubRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private EventService eventService;
    @Autowired private CsvExportHelper csvExportHelper;

    @Test
    void homeAndClubsHideViewEventsWhenClubHasNoEventsAndNoGeneralEventsOnHome() throws Exception {
        Club cyber = clubRepository.findByCodeIgnoreCase("CYBER").orElseThrow();
        Club robo = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow();

        // Home page shows clubs only, no general "Upcoming Campus Events", and no link for Cyber Cell (0 events)
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Cyber Cell")))
                .andExpect(content().string(containsString("No events yet")))
                .andExpect(content().string(containsString("/clubs/" + robo.getId())))
                .andExpect(content().string(not(containsString("/clubs/" + cyber.getId()))))
                .andExpect(content().string(not(containsString("Upcoming Campus Events"))));

        mockMvc.perform(get("/clubs"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/clubs/" + robo.getId())))
                .andExpect(content().string(not(containsString("/clubs/" + cyber.getId()))));
    }

    @Test
    @WithUserDetails("superadmin@bcetdgp.ac.in")
    void hostingEventMakesViewEventsAppearUnderClubAndValidatesDatesAndPoster() throws Exception {
        Club cyber = clubRepository.findByCodeIgnoreCase("CYBER").orElseThrow();
        User admin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElseThrow();

        // 1. To date before From date rejected
        EventFormDto invalidDates = new EventFormDto();
        invalidDates.setClubId(cyber.getId());
        invalidDates.setTitle("Bad Date Range Event");
        invalidDates.setDateFrom(LocalDate.now().plusDays(10));
        invalidDates.setDateTo(LocalDate.now().plusDays(8));
        invalidDates.setStartTime(LocalTime.of(10, 0));
        invalidDates.setEndTime(LocalTime.of(12, 0));
        invalidDates.setVenue("Room 101");
        invalidDates.setMaxCapacity(50);

        assertThatThrownBy(() -> eventService.createEvent(invalidDates, null, admin.getId(), true))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("To date");

        // 2. Oversized (> 2 MB) or non-image poster rejected
        byte[] over2Mb = new byte[(2 * 1024 * 1024) + 128];
        MockMultipartFile oversizedPoster = new MockMultipartFile("posterFile", "big.jpg", "image/jpeg", over2Mb);
        invalidDates.setDateTo(LocalDate.now().plusDays(11));

        assertThatThrownBy(() -> eventService.createEvent(invalidDates, oversizedPoster, admin.getId(), true))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("2 MB");

        MockMultipartFile exePoster = new MockMultipartFile("posterFile", "virus.exe", "application/octet-stream", new byte[]{1, 2, 3});
        assertThatThrownBy(() -> eventService.createEvent(invalidDates, exePoster, admin.getId(), true))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("PNG, JPG, JPEG, and WEBP");

        // 3. Host valid event via /admin/events/host and verify it appears under Cyber Cell
        MockMultipartFile validPoster = new MockMultipartFile("posterFile", "ctf.png", "image/png", new byte[]{1, 2, 3, 4});
        LocalDate from = LocalDate.now().plusDays(6);
        LocalDate to = LocalDate.now().plusDays(7);

        mockMvc.perform(multipart("/admin/events/host")
                        .file(validPoster)
                        .param("clubId", String.valueOf(cyber.getId()))
                        .param("title", "BCET Cyber Defense CTF")
                        .param("dateFrom", from.toString())
                        .param("dateTo", to.toString())
                        .param("startTime", "10:00")
                        .param("endTime", "16:00")
                        .param("venue", "Security Lab")
                        .param("maxCapacity", "60")
                        .param("description", "Campus CTF competition")
                        .with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/events"));

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/clubs/" + cyber.getId())));

        mockMvc.perform(get("/clubs/" + cyber.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BCET Cyber Defense CTF")))
                .andExpect(content().string(containsString("60")));
    }

    @Test
    @WithUserDetails("superadmin@bcetdgp.ac.in")
    void csvExportHasUtf8BomHeadersEscapingAndInjectionProtection() throws Exception {
        // Test CsvExportHelper directly with tricky special chars & formula injection payloads
        byte[] helperBytes = csvExportHelper.writeCsvWithBom(
                new String[]{"Sl. No.", "Name", "Notes"},
                List.of(List.of(1, "=CMD|' /C calc'!A0", "Comma, \"Quote\"\nNewline"),
                        List.of(2, "+1234", "@SUM(1+1)"),
                        List.of(3, "-100", "Normal Student"))
        );
        // UTF-8 BOM check (EF BB BF)
        assertThat(helperBytes[0]).isEqualTo((byte) 0xEF);
        assertThat(helperBytes[1]).isEqualTo((byte) 0xBB);
        assertThat(helperBytes[2]).isEqualTo((byte) 0xBF);

        String csvText = new String(helperBytes, 3, helperBytes.length - 3, StandardCharsets.UTF_8);
        assertThat(csvText).contains("Sl. No.,Name,Notes");
        assertThat(csvText).contains("'=CMD");
        assertThat(csvText).contains("'+1234");
        assertThat(csvText).contains("'@SUM(1+1)");
        assertThat(csvText).contains("'-100");
        assertThat(csvText).contains("\"Comma, \"\"Quote\"\"\nNewline\"");

        // Test live Admin per-event CSV + paginated Registrations page + Export All Registrations
        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();
        Event gdgEvent = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(gdg.getId()).get(0);

        mockMvc.perform(get("/admin/events/" + gdgEvent.getId() + "/registrations"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sl. No.")))
                .andExpect(content().string(containsString("Rohan Sen")))
                .andExpect(content().string(containsString("Download CSV")));

        MvcResult eventCsvResult = mockMvc.perform(get("/admin/events/" + gdgEvent.getId() + "/registrations.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("GDG_on_BCET_")))
                .andExpect(header().string("Content-Disposition", containsString("_registrations_")))
                .andReturn();

        byte[] body = eventCsvResult.getResponse().getContentAsByteArray();
        assertThat(body[0]).isEqualTo((byte) 0xEF);
        String eventCsv = new String(body, 3, body.length - 3, StandardCharsets.UTF_8);
        assertThat(eventCsv).contains("Sl. No.,Name,Email,Phone,Roll Number,Department,Year,Registration Status,Registered At,Attendance");
        assertThat(eventCsv).contains("student1@bcetdgp.ac.in");

        MvcResult allCsvResult = mockMvc.perform(get("/admin/registrations/export.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("All_Events_registrations_")))
                .andReturn();
        String allCsv = new String(allCsvResult.getResponse().getContentAsByteArray(), 3,
                allCsvResult.getResponse().getContentAsByteArray().length - 3, StandardCharsets.UTF_8);
        assertThat(allCsv).contains("Sl. No.,Club Name,Event Name,Event Dates,Name,Email");
    }

    @Test
    @WithUserDetails("student1@bcetdgp.ac.in")
    void studentCannotDownloadAdminOrClubHeadCsvAndGets403() throws Exception {
        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();
        Long gdgEventId = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(gdg.getId()).get(0).getId();

        mockMvc.perform(get("/admin/events/" + gdgEventId + "/registrations.csv"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/admin/registrations/export.csv"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/club-head/events/" + gdgEventId + "/registrations.csv"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("robonixx.head@bcetdgp.ac.in")
    void otherClubHeadGets403OnDifferentClubRegistrationsCsv() throws Exception {
        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();
        Long gdgEventId = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(gdg.getId()).get(0).getId();

        mockMvc.perform(get("/club-head/events/" + gdgEventId + "/registrations.csv"))
                .andExpect(status().isForbidden());
    }
}
