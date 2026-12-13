package com.bcet.club.controller;

import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.service.ProposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/requests")
@RequiredArgsConstructor
public class AdminProposalController {

    private final ProposalService proposalService;

    @GetMapping
    public String listRequests(Model model) {
        model.addAttribute("requests", proposalService.getAllRequestsForAdmin());
        return "admin/requests";
    }

    @PostMapping("/{id}/approve")
    public String approve(
            @PathVariable Long id,
            @RequestParam(required = false) String remarks,
            RedirectAttributes redirectAttributes) {
        try {
            proposalService.approveRequest(id, remarks);
            redirectAttributes.addFlashAttribute("successMessage", "Request approved and published!");
        } catch (BusinessException | DuplicateResourceException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/requests";
    }

    @PostMapping("/{id}/reject")
    public String reject(
            @PathVariable Long id,
            @RequestParam(required = false) String remarks,
            RedirectAttributes redirectAttributes) {
        try {
            proposalService.rejectRequest(id, remarks);
            redirectAttributes.addFlashAttribute("successMessage", "Request rejected.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/requests";
    }
}
