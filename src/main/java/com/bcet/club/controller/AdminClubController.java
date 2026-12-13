package com.bcet.club.controller;

import com.bcet.club.dto.ClubFormDto;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.exception.DuplicateResourceException;
import com.bcet.club.service.ClubService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Super Admin controller for managing BCET clubs, club logos, active states, and Club Head assignments.
 */
@Controller
@RequestMapping("/admin/clubs")
@RequiredArgsConstructor
public class AdminClubController {

    private final ClubService clubService;

    @GetMapping
    public String listClubs(Model model) {
        model.addAttribute("clubs", clubService.getAllClubs());
        return "admin/clubs/list";
    }

    @GetMapping("/new")
    public String newClubForm(Model model) {
        model.addAttribute("clubForm", new ClubFormDto());
        model.addAttribute("isEdit", false);
        return "admin/clubs/form";
    }

    @PostMapping
    public String createClub(
            @Valid @ModelAttribute("clubForm") ClubFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "logoFile", required = false) MultipartFile logoFile,
            Model model,
            RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", false);
            return "admin/clubs/form";
        }

        try {
            clubService.createClub(form, logoFile);
            redirectAttributes.addFlashAttribute("successMessage", "Club created successfully.");
            return "redirect:/admin/clubs";
        } catch (DuplicateResourceException | BusinessException ex) {
            bindingResult.reject("clubError", ex.getMessage());
            model.addAttribute("isEdit", false);
            return "admin/clubs/form";
        }
    }

    @GetMapping("/{id}/edit")
    public String editClubForm(@PathVariable Long id, Model model) {
        model.addAttribute("clubForm", clubService.getClubForm(id));
        model.addAttribute("isEdit", true);
        return "admin/clubs/form";
    }

    @PostMapping("/{id}")
    public String updateClub(
            @PathVariable Long id,
            @Valid @ModelAttribute("clubForm") ClubFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "logoFile", required = false) MultipartFile logoFile,
            Model model,
            RedirectAttributes redirectAttributes) {

        form.setId(id);
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "admin/clubs/form";
        }

        try {
            clubService.updateClub(id, form, logoFile);
            redirectAttributes.addFlashAttribute("successMessage", "Club updated successfully.");
            return "redirect:/admin/clubs";
        } catch (DuplicateResourceException | BusinessException ex) {
            bindingResult.reject("clubError", ex.getMessage());
            model.addAttribute("isEdit", true);
            return "admin/clubs/form";
        }
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleClubActive(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        clubService.toggleClubActive(id);
        redirectAttributes.addFlashAttribute("successMessage", "Club status updated.");
        return "redirect:/admin/clubs";
    }

    @GetMapping("/{id}/heads")
    public String manageClubHeads(@PathVariable Long id, Model model) {
        model.addAttribute("club", clubService.getClubSummary(id));
        model.addAttribute("clubHeads", clubService.getClubHeads(id));
        model.addAttribute("candidates", clubService.listEligibleClubHeadCandidates());
        return "admin/clubs/heads";
    }

    @PostMapping("/{id}/heads/assign")
    public String assignClubHead(
            @PathVariable Long id,
            @RequestParam Long userId,
            RedirectAttributes redirectAttributes) {
        try {
            clubService.assignClubHead(id, userId);
            redirectAttributes.addFlashAttribute("successMessage", "Club Head assigned successfully.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/clubs/" + id + "/heads";
    }

    @PostMapping("/{id}/heads/{userId}/remove")
    public String removeClubHead(
            @PathVariable Long id,
            @PathVariable Long userId,
            RedirectAttributes redirectAttributes) {
        clubService.removeClubHead(id, userId);
        redirectAttributes.addFlashAttribute("successMessage", "Club Head removed.");
        return "redirect:/admin/clubs/" + id + "/heads";
    }
}
