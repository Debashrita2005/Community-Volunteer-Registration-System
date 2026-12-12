package com.bcet.club;

import com.bcet.club.dto.AttendanceBatchForm;
import com.bcet.club.dto.RegistrationViewDto;
import com.bcet.club.entity.*;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.UnauthorizedAccessException;
import com.bcet.club.repository.*;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
@Transactional
class Phase4ApprovalAttendanceCompletionTest {

    @Autowired private EventOperationsService operationsService;
    @Autowired private RegistrationService registrationService;
    @Autowired private ClubRepository clubRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private MockMvc mockMvc;

    @Test
    void approvalOwnershipAttendanceQrCheckInCompletionAndCsvExportWork() {
        User roboHead = userRepository.findByEmail("robonixx.head@bcetdgp.ac.in").orElseThrow();
        User gdgHead = userRepository.findByEmail("gdg.head@bcetdgp.ac.in").orElseThrow();
        User admin = userRepository.findByEmail("superadmin@bcetdgp.ac.in").orElseThrow();
        User s1 = userRepository.findByEmail("student1@bcetdgp.ac.in").orElseThrow();
        User s2 = userRepository.findByEmail("student2@bcetdgp.ac.in").orElseThrow();

        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();
        Event gdgEvent = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(gdg.getId()).get(0);
        Registration s1Pending = registrationRepository.findByStudentIdAndEventId(s1.getId(), gdgEvent.getId())
                .orElseThrow();
        assertThat(s1Pending.getStatus()).isEqualTo(RegistrationStatus.PENDING);

        // Ownership check: Robonixx Head cannot approve or view GDG event registrations
        assertThatThrownBy(() -> operationsService.approveRegistration(s1Pending.getId(), roboHead.getId(), false))
                .isInstanceOf(UnauthorizedAccessException.class);
        assertThatThrownBy(() -> operationsService.getRegistrationsForEvent(gdgEvent.getId(), roboHead.getId(), false))
                .isInstanceOf(UnauthorizedAccessException.class);

        // GDG Head approves s1, and Super Admin registers & approves/rejects s2
        operationsService.approveRegistration(s1Pending.getId(), gdgHead.getId(), false);
        assertThat(registrationRepository.findById(s1Pending.getId()).orElseThrow().getStatus())
                .isEqualTo(RegistrationStatus.APPROVED);

        Registration s2Reg = registrationService.registerStudentForEvent(s2.getId(), gdgEvent.getId());
        operationsService.approveRegistration(s2Reg.getId(), admin.getId(), true);

        // Attendance blocked while event is still UPCOMING
        assertThatThrownBy(() -> operationsService.markAttendance(
                gdgEvent.getId(), s1Pending.getId(), true, gdgHead.getId(), false))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Ongoing");

        // Start event -> ONGOING, enabling QR check-in and batch attendance
        operationsService.startEvent(gdgEvent.getId(), gdgHead.getId(), false);
        assertThat(eventRepository.findById(gdgEvent.getId()).orElseThrow().getStatus())
                .isEqualTo(EventStatus.ONGOING);

        // Invalid QR token rejected; valid QR token marks s1 present
        assertThatThrownBy(() -> operationsService.checkInByQrToken(s1.getId(), gdgEvent.getId(), "invalid-token"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Invalid QR");

        operationsService.checkInByQrToken(s1.getId(), gdgEvent.getId(), gdgEvent.getQrCheckInToken());

        // Batch form reflects s1=true, mark s2=false explicitly and save
        AttendanceBatchForm batchForm = operationsService.buildAttendanceForm(gdgEvent.getId(), gdgHead.getId(), false);
        assertThat(batchForm.getEntries()).hasSize(2);
        batchForm.getEntries().forEach(entry -> {
            if (entry.getRegistrationId().equals(s1Pending.getId())) {
                assertThat(entry.isPresent()).isTrue();
            } else {
                entry.setPresent(false);
            }
        });
        operationsService.saveBatchAttendance(gdgEvent.getId(), batchForm, gdgHead.getId(), false);

        // Complete event
        operationsService.completeEvent(gdgEvent.getId(), gdgHead.getId(), false);
        assertThat(eventRepository.findById(gdgEvent.getId()).orElseThrow().getStatus())
                .isEqualTo(EventStatus.COMPLETED);

        // Verify registration view & CSV export
        List<RegistrationViewDto> views = operationsService.getRegistrationsForEvent(gdgEvent.getId(), gdgHead.getId(), false);
        assertThat(views).hasSize(2);

        String csv = operationsService.exportEventParticipantsCsv(gdgEvent.getId(), gdgHead.getId(), false);
        assertThat(csv).contains("Student Name,Roll Number,Department");
        assertThat(csv).contains(s1.getRollNumber());
        assertThat(csv).contains("Present");
        assertThat(csv).contains("Absent");
    }

    @Test
    @WithUserDetails("gdg.head@bcetdgp.ac.in")
    void gdgHeadCanRenderManageQrAndCsvEndpoints() throws Exception {
        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();
        Long gdgEventId = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(gdg.getId()).get(0).getId();

        mockMvc.perform(get("/club-head/events/" + gdgEventId + "/manage"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/club-head/events/" + gdgEventId + "/checkin-qr"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_PNG));

        mockMvc.perform(get("/club-head/events/" + gdgEventId + "/participants.csv"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    @Test
    @WithUserDetails("robonixx.head@bcetdgp.ac.in")
    void robonixxHeadGetsForbiddenOnGdgManageEndpoint() throws Exception {
        Club gdg = clubRepository.findByCodeIgnoreCase("GDG").orElseThrow();
        Long gdgEventId = eventRepository.findByClubIdOrderByDateFromAscStartTimeAsc(gdg.getId()).get(0).getId();

        mockMvc.perform(get("/club-head/events/" + gdgEventId + "/manage"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails("superadmin@bcetdgp.ac.in")
    void adminRegistrationsPageRenders() throws Exception {
        mockMvc.perform(get("/admin/registrations"))
                .andExpect(status().isOk());
    }
}
