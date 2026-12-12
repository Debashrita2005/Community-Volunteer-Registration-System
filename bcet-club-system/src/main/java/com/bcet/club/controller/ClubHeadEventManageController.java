package com.bcet.club.controller;

import com.bcet.club.dto.AttendanceBatchForm;
import com.bcet.club.dto.CertificateViewDto;
import com.bcet.club.dto.EventSummaryDto;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.CertificateService;
import com.bcet.club.service.EventOperationsService;
import com.bcet.club.service.EventService;
import com.bcet.club.util.QrCodeGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.nio.charset.StandardCharsets;

/**
 * Club Head controller for registration approvals, attendance marking, QR check-in code,
 * event completion, and participant CSV export.
 */
@Controller
@RequestMapping("/club-head/events/{eventId}")
@RequiredArgsConstructor
public class ClubHeadEventManageController {

    private final EventService eventService;
    private final EventOperationsService operationsService;
    private final CertificateService certificateService;
    private final QrCodeGenerator qrCodeGenerator;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @GetMapping("/manage")
    public String manageEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            Model model) {
        // Ownership check enforced via operationsService
        model.addAttribute("registrations", operationsService.getRegistrationsForEvent(eventId, principal.getId(), false));
        model.addAttribute("attendanceForm", operationsService.buildAttendanceForm(eventId, principal.getId(), false));
        model.addAttribute("certificates", certificateService.getEventCertificates(eventId, principal.getId(), false));
        model.addAttribute("event", eventService.getEventSummary(eventId));
        return "club-head/events/manage";
    }

    @PostMapping("/registrations/{regId}/approve")
    public String approveRegistration(
            @PathVariable Long eventId,
            @PathVariable Long regId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.approveRegistration(regId, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Registration approved.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events/" + eventId + "/manage";
    }

    @PostMapping("/registrations/{regId}/reject")
    public String rejectRegistration(
            @PathVariable Long eventId,
            @PathVariable Long regId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.rejectRegistration(regId, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Registration rejected.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events/" + eventId + "/manage";
    }

    @PostMapping("/start")
    public String startEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.startEvent(eventId, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Event started (Ongoing). Attendance & QR check-in are now active.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events/" + eventId + "/manage";
    }

    @PostMapping("/complete")
    public String completeEvent(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.completeEvent(eventId, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event marked as Completed and eligible certificates published!");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events/" + eventId + "/manage";
    }

    @PostMapping("/publish-certificates")
    public String publishCertificates(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            int count = certificateService.publishCertificatesForEvent(eventId, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage",
                    count > 0 ? count + " certificate(s) published for present participants."
                              : "All eligible present participants already have certificates.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events/" + eventId + "/manage";
    }

    @GetMapping("/certificates/{certId}/download")
    public ResponseEntity<byte[]> downloadClubHeadCopy(
            @PathVariable Long eventId,
            @PathVariable Long certId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        operationsService.getRegistrationsForEvent(eventId, principal.getId(), false);
        CertificateViewDto cert = certificateService.getCertificateForDownload(certId, principal.getId(), true);
        byte[] pdf = certificateService.generateCertificatePdf(certId, principal.getId(), true);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + cert.getCertificateNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PostMapping("/attendance")
    public String submitAttendance(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            @ModelAttribute("attendanceForm") AttendanceBatchForm attendanceForm,
            RedirectAttributes redirectAttributes) {
        try {
            operationsService.saveBatchAttendance(eventId, attendanceForm, principal.getId(), false);
            redirectAttributes.addFlashAttribute("successMessage", "Attendance records saved.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/club-head/events/" + eventId + "/manage";
    }

    @GetMapping("/checkin-qr")
    public ResponseEntity<byte[]> qrCheckInImage(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        operationsService.getRegistrationsForEvent(eventId, principal.getId(), false);
        EventSummaryDto event = eventService.getEventSummary(eventId);
        String url = baseUrl + "/student/checkin?eventId=" + eventId + "&token=" + event.getQrCheckInToken();
        byte[] png = qrCodeGenerator.generatePng(url, 220, 220);
        return ResponseEntity.ok()
                .contentType(MediaType.IMAGE_PNG)
                .body(png);
    }

    @GetMapping("/registrations.csv")
    public ResponseEntity<byte[]> exportRegistrationsCsv(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        byte[] csv = operationsService.exportEventRegistrationsCsvBytes(eventId, principal.getId(), false);
        String filename = operationsService.buildEventRegistrationsCsvFilename(eventId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @GetMapping("/participants.csv")
    public ResponseEntity<byte[]> exportParticipantsCsv(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal) {
        byte[] csv = operationsService.exportEventParticipantsCsv(eventId, principal.getId(), false)
                .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"event-" + eventId + "-participants.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
