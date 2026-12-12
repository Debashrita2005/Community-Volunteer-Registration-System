package com.community.volunteer.controller;

import com.community.volunteer.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.nio.charset.StandardCharsets;

/**
 * Admin controller for viewing participation/event-wise reports and exporting CSV files.
 */
@Controller
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final AdminService adminService;

    @GetMapping
    public String reportsPage(Model model) {
        model.addAttribute("volunteerRows", adminService.getVolunteerParticipationReport());
        model.addAttribute("eventRows", adminService.getEventWiseReport());
        return "admin/reports/index";
    }

    @GetMapping("/volunteers.csv")
    public ResponseEntity<byte[]> downloadVolunteerReportCsv() {
        byte[] csv = adminService.exportVolunteerReportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"volunteer-participation-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }

    @GetMapping("/events.csv")
    public ResponseEntity<byte[]> downloadEventReportCsv() {
        byte[] csv = adminService.exportEventReportCsv().getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"event-wise-report.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csv);
    }
}
