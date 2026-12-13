package com.bcet.club.controller;

import com.bcet.club.dto.ProposalRequestDto;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.ClubService;
import com.bcet.club.service.ProposalService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/student/requests")
@RequiredArgsConstructor
public class StudentProposalController {

    private final ProposalService proposalService;
    private final ClubService clubService;

    @GetMapping
    public String requestsPage(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        if (!model.containsAttribute("proposalForm")) {
            model.addAttribute("proposalForm", new ProposalRequestDto());
        }
        model.addAttribute("clubs", clubService.getActiveClubs());
        model.addAttribute("myRequests", proposalService.getMyRequests(principal.getId()));
        return "student/requests";
    }

    @PostMapping("/event")
    public String submitEventRequest(
            @ModelAttribute("proposalForm") ProposalRequestDto form,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            proposalService.submitEventRequest(principal.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Event request submitted! It will appear for students once verified by Admin.");
        } catch (BusinessException | DuplicateResourceException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/requests";
    }

    @PostMapping("/club")
    public String submitClubRequest(
            @ModelAttribute("proposalForm") ProposalRequestDto form,
            @AuthenticationPrincipal CustomUserDetails principal,
            RedirectAttributes redirectAttributes) {
        try {
            proposalService.submitClubFormationRequest(principal.getId(), form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Club formation request submitted for Admin review.");
        } catch (BusinessException | DuplicateResourceException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/student/requests";
    }
}
