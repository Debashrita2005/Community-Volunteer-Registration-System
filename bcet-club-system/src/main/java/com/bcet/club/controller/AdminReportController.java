package com.bcet.club.controller;

import com.bcet.club.service.DashboardReportService;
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
 * Super Admin reports controller providing club-wise, event-wise, and student participation views & CSV downloads.
 */
@Controller
@RequestMapping("/admin/reports")
@RequiredArgsConstructor
public class AdminReportController {

    private final DashboardReportService reportService;

    @GetMapping
    public String reportsPage(Model model) {
        model.addAttribute("clubReports", reportService.getClubWiseReport());
        model.addAttribute("eventReports", reportService.getEventWiseReport());
        model.addAttribute("studentReports", reportService.getStudentParticipationReport());
        return "admin/reports";
    }

    @GetMapping("/clubs.csv")
    public ResponseEntity<byte[]> exportClubsCsv() {
        return csvResponse("bcet-club-participation-report.csv", reportService.exportClubReportCsv());
    }

    @GetMapping("/events.csv")
    public ResponseEntity<byte[]> exportEventsCsv() {
        return csvResponse("bcet-event-participation-report.csv", reportService.exportEventReportCsv());
    }

    @GetMapping("/students.csv")
    public ResponseEntity<byte[]> exportStudentsCsv() {
        return csvResponse("bcet-student-participation-report.csv", reportService.exportStudentReportCsv());
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String content) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(content.getBytes(StandardCharsets.UTF_8));
    }
}
