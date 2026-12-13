package com.bcet.club.controller;

import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.FeedbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/events")
@RequiredArgsConstructor
public class FeedbackController {

    private final FeedbackService feedbackService;

    @PostMapping("/{eventId}/feedback")
    public String submitFeedback(
            @PathVariable Long eventId,
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam int rating,
            @RequestParam(required = false) String comment,
            RedirectAttributes redirectAttributes) {
        try {
            feedbackService.submitFeedback(eventId, principal.getId(), rating, comment);
            redirectAttributes.addFlashAttribute("successMessage", "Thank you for your feedback!");
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/events/" + eventId;
    }
}
