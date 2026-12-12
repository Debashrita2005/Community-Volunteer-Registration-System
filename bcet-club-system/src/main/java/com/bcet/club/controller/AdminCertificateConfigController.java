package com.bcet.club.controller;

import com.bcet.club.dto.CertificateConfigFormDto;
import com.bcet.club.exception.BusinessException;
import com.bcet.club.service.CertificateService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Super Admin controller for configuring BCET certificate branding, logo, and signatory details.
 */
@Controller
@RequestMapping("/admin/certificate-settings")
@RequiredArgsConstructor
public class AdminCertificateConfigController {

    private final CertificateService certificateService;

    @GetMapping
    public String editSettings(Model model) {
        model.addAttribute("configForm", certificateService.getCertificateConfigForm());
        return "admin/certificate-settings";
    }

    @PostMapping
    public String updateSettings(
            @Valid @ModelAttribute("configForm") CertificateConfigFormDto form,
            BindingResult bindingResult,
            @RequestParam(value = "collegeLogoFile", required = false) MultipartFile collegeLogoFile,
            @RequestParam(value = "principalSigFile", required = false) MultipartFile principalSigFile,
            @RequestParam(value = "coordinatorSigFile", required = false) MultipartFile coordinatorSigFile,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return "admin/certificate-settings";
        }

        try {
            certificateService.updateCertificateConfig(
                    form, collegeLogoFile, principalSigFile, coordinatorSigFile);
            redirectAttributes.addFlashAttribute("successMessage", "Certificate template settings updated.");
            return "redirect:/admin/certificate-settings";
        } catch (BusinessException ex) {
            bindingResult.reject("configError", ex.getMessage());
            return "admin/certificate-settings";
        }
    }
}
