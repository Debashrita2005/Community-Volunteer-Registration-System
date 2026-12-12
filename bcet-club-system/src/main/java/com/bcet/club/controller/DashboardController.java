package com.bcet.club.controller;

import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.DashboardReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves real analytics dashboards for Club Heads and Super Admins.
 */
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardReportService dashboardReportService;

    @GetMapping("/club-head/dashboard")
    public String clubHeadDashboard(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("dashboard", dashboardReportService.getClubHeadDashboard(principal.getId()));
        return "club-head/dashboard";
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        model.addAttribute("dashboard", dashboardReportService.getAdminDashboard());
        return "admin/dashboard";
    }
}
