package com.bcet.club;

import com.bcet.club.dto.CertificateConfigFormDto;
import com.bcet.club.dto.CertificateViewDto;
import com.bcet.club.dto.EventFormDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.CertificateService;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.service.EventService;
import com.bcet.club.service.RegistrationService;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase5CertificateVerificationTest {

    @Autowired private CertificateService certificateService;
    @Autowired private EventService eventService;
    @Autowired private EventOperationsService operationsService;
    @Autowired private RegistrationService registrationService;
    @Autowired private ClubRepository clubRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private CertificateRepository certificateRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void certificateEligibilityUniqueNumberA4LandscapePdfAndIdorChecks() throws Exception {
        User roboHead = userRepository.findByEmail("robonixx.head@bcetdgp.ac.in").orElseThrow();
        User gdgHead = userRepository.findByEmail("gdg.head@bcetdgp.ac.in").orElseThrow();
        User s1 = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        User s2 = userRepository.findByEmail("student2@bcetdgp.ac.in").orElseThrow();
        Club robo = clubRepository.findByCodeIgnoreCase("ROBO").orElseThrow();

        // 1. Event with certificates disabled rejects publishing even after completion
        EventFormDto noCertDto = new EventFormDto();
        noCertDto.setTitle("Robonixx Internal Briefing");
        noCertDto.setDescription("Briefing without certificates.");
        noCertDto.setClubId(robo.getId());
        noCertDto.setCategory(EventCategory.SEMINAR);
        noCertDto.setDateFrom(LocalDate.now().plusDays(4));
        noCertDto.setDateTo(LocalDate.now().plusDays(4));
        noCertDto.setStartTime(LocalTime.of(10, 0));
        noCertDto.setEndTime(LocalTime.of(11, 0));
        noCertDto.setVenue("Seminar Room 1");
        noCertDto.setMaxCapacity(20);
        noCertDto.setRegistrationDeadline(LocalDateTime.now().plusDays(3));
        noCertDto.setCertificateEnabled(false);
        noCertDto.setAutoApprove(true);

        Event noCertEvent = eventService.createEvent(noCertDto, null, roboHead.getId(), false);
        operationsService.completeEvent(noCertEvent.getId(), roboHead.getId(), false);
        assertThatThrownBy(() -> certificateService.publishCertificatesForEvent(noCertEvent.getId(), roboHead.getId(), false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("disabled");

        // 2. Certificate-enabled event: s1 PRESENT, s2 ABSENT
        EventFormDto certDto = new EventFormDto();
        certDto.setTitle("BCET Autonomous Rover Sprint");
        certDto.setDescription("Build and race autonomous rovers.");
        certDto.setClubId(robo.getId());
        certDto.setCategory(EventCategory.COMPETITION);
        certDto.setDateFrom(LocalDate.now().plusDays(8));
        certDto.setDateTo(LocalDate.now().plusDays(9));
        certDto.setStartTime(LocalTime.of(9, 30));
        certDto.setEndTime(LocalTime.of(16, 30));
        certDto.setVenue("Main Ground");
        certDto.setMaxCapacity(50);
        certDto.setRegistrationDeadline(LocalDateTime.now().plusDays(7));
        certDto.setCertificateEnabled(true);
        certDto.setAutoApprove(true);

        Event certEvent = eventService.createEvent(certDto, null, roboHead.getId(), false);
        Registration r1 = registrationService.registerStudentForEvent(s1.getId(), certEvent.getId());
        Registration r2 = registrationService.registerStudentForEvent(s2.getId(), certEvent.getId());

        // Cannot publish before completion
        assertThatThrownBy(() -> certificateService.publishCertificatesForEvent(certEvent.getId(), roboHead.getId(), false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("COMPLETED");

        // Start, mark s1 present, s2 absent, then complete
        operationsService.startEvent(certEvent.getId(), roboHead.getId(), false);
        operationsService.markAttendance(certEvent.getId(), r1.getId(), true, roboHead.getId(), false);
        operationsService.markAttendance(certEvent.getId(), r2.getId(), false, roboHead.getId(), false);

        // Cross-club ownership blocked
        assertThatThrownBy(() -> certificateService.publishCertificatesForEvent(certEvent.getId(), gdgHead.getId(), false))
                .isInstanceOf(UnauthorizedAccessException.class);

        operationsService.completeEvent(certEvent.getId(), roboHead.getId(), false);

        // Verify only s1 received a certificate (s2 was absent)
        List<CertificateViewDto> eventCerts = certificateService.getEventCertificates(certEvent.getId(), roboHead.getId(), false);
        assertThat(eventCerts).hasSize(1);
        CertificateViewDto s1Cert = eventCerts.get(0);
        assertThat(s1Cert.getStudentId()).isEqualTo(s1.getId());
        assertThat(s1Cert.getCertificateNumber()).startsWith("BCET-ROBO-" + certEvent.getDateFrom().getYear() + "-");

        // IDOR check: s2 cannot download s1's certificate
        assertThatThrownBy(() -> certificateService.generateCertificatePdf(s1Cert.getId(), s2.getId(), false))
                .isInstanceOf(UnauthorizedAccessException.class);

        // Generate PDF and verify A4 landscape + OpenPDF text contents
        byte[] pdfBytes = certificateService.generateCertificatePdf(s1Cert.getId(), s1.getId(), false);
        assertThat(pdfBytes).isNotEmpty();

        try (PdfReader reader = new PdfReader(pdfBytes)) {
            assertThat(reader.getNumberOfPages()).isEqualTo(1);
            Rectangle pageSize = reader.getPageSizeWithRotation(1);
            assertThat(pageSize.getWidth()).isGreaterThan(pageSize.getHeight()); // A4 Landscape (842 x 595)

            String text = new PdfTextExtractor(reader).getTextFromPage(1);
            assertThat(text).contains("CERTIFICATE OF PARTICIPATION");
            assertThat(text).contains(s1.getName());
            assertThat(text).contains(s1.getRollNumber());
            assertThat(text).contains("BCET Autonomous Rover Sprint");
            assertThat(text).contains(s1Cert.getCertificateNumber());
        }

        // Verify config update works
        CertificateConfigFormDto cfgForm = certificateService.getCertificateConfigForm();
        cfgForm.setPrincipalName("Dr. N. K. Sen");
        CertificateConfig updated = certificateService.updateCertificateConfig(cfgForm, null, null, null);
        assertThat(updated.getPrincipalName()).isEqualTo("Dr. N. K. Sen");
    }

    @Test
    void publicVerificationWorksWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/verify")).andExpect(status().isOk());

        mockMvc.perform(get("/verify/BCET-CODE-2026-0001"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Rohan Sen")))
                .andExpect(content().string(containsString("Code Vision Winter Hackathon")));

        mockMvc.perform(get("/verify/BCET-INVALID-9999"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Certificate Not Found")));
    }

    @Test
    @WithUserDetails("student1@bcetdgp.ac.in")
    void studentCanListAndDownloadOwnCertificatePdf() throws Exception {
        Certificate seededCert = certificateRepository.findByCertificateNumber("BCET-CODE-2026-0001")
                .orElseThrow();

        mockMvc.perform(get("/student/certificates"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BCET-CODE-2026-0001")));

        mockMvc.perform(get("/student/certificates/" + seededCert.getId() + "/download"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("BCET-CODE-2026-0001.pdf")));
    }

    @Test
    @WithUserDetails("student2@bcetdgp.ac.in")
    void studentGetsForbiddenDownloadingAnotherStudentsCertificate() throws Exception {
        Certificate seededCert = certificateRepository.findByCertificateNumber("BCET-CODE-2026-0001")
                .orElseThrow();

        mockMvc.perform(get("/student/certificates/" + seededCert.getId() + "/download"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("superadmin@bcetdgp.ac.in")
    void superAdminCertificateSettingsPageRenders() throws Exception {
        mockMvc.perform(get("/admin/certificate-settings"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Certificate Template Settings")));
    }
}
