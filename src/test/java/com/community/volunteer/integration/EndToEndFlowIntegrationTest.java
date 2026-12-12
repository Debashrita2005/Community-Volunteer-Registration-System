package com.community.volunteer.integration;

import com.community.volunteer.entity.Certificate;
import com.community.volunteer.entity.Event;
import com.community.volunteer.entity.Registration;
import com.community.volunteer.entity.User;
import com.community.volunteer.repository.CertificateRepository;
import com.community.volunteer.repository.EventRepository;
import com.community.volunteer.repository.RegistrationRepository;
import com.community.volunteer.repository.UserRepository;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Step 5 QA full 9-step end-to-end workflow test simulating Admin, Coordinator, and Volunteer
 * interactions through HTTP requests, including PDF content verification and CSV report assertions.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class EndToEndFlowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private CertificateRepository certificateRepository;

    @Test
    void completeNineStepVolunteerLifecycleEndToEnd() throws Exception {
        // 1. Admin logs in, creates a coordinator and an event assigned to that coordinator
        MockHttpSession adminSession = loginAs("admin@example.com", "Admin@123", "/admin/dashboard");

        mockMvc.perform(post("/admin/users/coordinators").session(adminSession).with(csrf())
                        .param("name", "E2E Coordinator")
                        .param("email", "e2e.coord@example.com")
                        .param("phone", "555-7700")
                        .param("address", "10 Civic Way")
                        .param("password", "Coord@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/users?role=COORDINATOR"));

        User e2eCoord = userRepository.findByEmail("e2e.coord@example.com").orElseThrow();
        String eventDate = LocalDate.now().plusDays(7).toString();

        mockMvc.perform(post("/admin/events").session(adminSession).with(csrf())
                        .param("name", "E2E Solar Awareness Camp")
                        .param("description", "Community clean energy outreach")
                        .param("category", "OTHER")
                        .param("date", eventDate)
                        .param("startTime", "09:00")
                        .param("endTime", "13:00")
                        .param("location", "Solar Plaza")
                        .param("maxCapacity", "15")
                        .param("durationHours", "4.0")
                        .param("coordinatorId", e2eCoord.getId().toString())
                        .param("status", "UPCOMING"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/events"));

        Event createdEvent = eventRepository.findByCoordinatorIdOrderByDateAscStartTimeAsc(e2eCoord.getId())
                .stream()
                .filter(e -> "E2E Solar Awareness Camp".equals(e.getName()))
                .findFirst()
                .orElseThrow();

        // 2. A new volunteer registers and logs in
        mockMvc.perform(post("/register").with(csrf())
                        .param("name", "E2E Volunteer")
                        .param("email", "e2e.vol@example.com")
                        .param("phone", "555-8800")
                        .param("address", "22 Oak Ave")
                        .param("password", "VolPass@123")
                        .param("confirmPassword", "VolPass@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        MockHttpSession volSession = loginAs("e2e.vol@example.com", "VolPass@123", "/volunteer/dashboard");
        User e2eVol = userRepository.findByEmail("e2e.vol@example.com").orElseThrow();

        // 3. Volunteer finds the event with search/filter and registers
        mockMvc.perform(get("/events").session(volSession)
                        .param("keyword", "Solar")
                        .param("category", "OTHER")
                        .param("availableOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("E2E Solar Awareness Camp")));

        mockMvc.perform(post("/volunteer/events/" + createdEvent.getId() + "/register")
                        .session(volSession).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/events/" + createdEvent.getId()));

        Registration reg = registrationRepository.findByVolunteerIdAndEventId(e2eVol.getId(), createdEvent.getId())
                .orElseThrow();

        // 4. Admin approves the registration
        mockMvc.perform(post("/admin/registrations/" + reg.getId() + "/approve")
                        .session(adminSession).with(csrf()))
                .andExpect(status().is3xxRedirection());

        // 5. Volunteer receives a notification (submission + approval)
        mockMvc.perform(get("/notifications").session(volSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("E2E Solar Awareness Camp")))
                .andExpect(content().string(containsString("approved")));

        // 6. Coordinator marks event COMPLETED and marks attendance as present
        MockHttpSession coordSession = loginAs("e2e.coord@example.com", "Coord@123", "/coordinator/dashboard");

        mockMvc.perform(post("/coordinator/events/" + createdEvent.getId() + "/complete")
                        .session(coordSession).with(csrf()))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(post("/coordinator/events/" + createdEvent.getId() + "/attendance")
                        .session(coordSession).with(csrf())
                        .param("entries[0].registrationId", reg.getId().toString())
                        .param("entries[0].volunteerName", e2eVol.getName())
                        .param("entries[0].volunteerEmail", e2eVol.getEmail())
                        .param("entries[0].present", "true")
                        .param("entries[0].hoursCompleted", "4.0"))
                .andExpect(status().is3xxRedirection());

        // 7. Volunteer's total hours update and certificate is generated
        mockMvc.perform(get("/volunteer/dashboard").session(volSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("4.0 hrs")));

        Certificate cert = certificateRepository.findByVolunteerIdAndEventId(e2eVol.getId(), createdEvent.getId())
                .orElseThrow();

        // 8. Volunteer downloads the PDF and it contains name, event, date, hours, and certificate number
        MvcResult pdfResult = mockMvc.perform(get("/volunteer/certificates/" + cert.getId() + "/download")
                        .session(volSession))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/pdf"))
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        try (PdfReader reader = new PdfReader(pdfBytes)) {
            PdfTextExtractor extractor = new PdfTextExtractor(reader);
            String pdfText = extractor.getTextFromPage(1);
            assertThat(pdfText).contains("E2E Volunteer");
            assertThat(pdfText).contains("E2E Solar Awareness Camp");
            assertThat(pdfText).contains("4.0 hrs");
            assertThat(pdfText).contains(cert.getCertificateNumber());
        }

        // 9. Admin dashboard counts and CSV report reflect this data
        mockMvc.perform(get("/admin/dashboard").session(adminSession))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("7.0 hrs"))); // 3.0 seeded + 4.0 E2E

        MvcResult volCsvResult = mockMvc.perform(get("/admin/reports/volunteers.csv").session(adminSession))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(volCsvResult.getResponse().getContentAsString())
                .contains("E2E Volunteer,e2e.vol@example.com,555-8800,Active,1,1,1,4.0");

        MvcResult eventCsvResult = mockMvc.perform(get("/admin/reports/events.csv").session(adminSession))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(eventCsvResult.getResponse().getContentAsString())
                .contains("E2E Solar Awareness Camp,Other," + eventDate + ",Completed,E2E Coordinator,15,1,1,1,4.0");
    }

    private MockHttpSession loginAs(String email, String password, String expectedRedirect) throws Exception {
        MvcResult result = mockMvc.perform(formLogin("/login")
                        .user("email", email)
                        .password(password))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(expectedRedirect))
                .andReturn();
        return (MockHttpSession) result.getRequest().getSession();
    }
}
