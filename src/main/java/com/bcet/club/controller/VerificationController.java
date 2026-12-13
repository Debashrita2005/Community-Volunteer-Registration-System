package com.bcet.club.controller;

import com.bcet.club.dto.CertificateViewDto;
import com.bcet.club.service.CertificateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

/**
 * Public certificate authenticity verification controller accessible without login.
 */
@Controller
@RequestMapping("/verify")
@RequiredArgsConstructor
public class VerificationController {

    private final CertificateService certificateService;

    @GetMapping
    public String verifyLookup(@RequestParam(value = "certificateNumber", required = false) String certificateNumber) {
        if (certificateNumber != null && !certificateNumber.isBlank()) {
            return "redirect:/verify/" + certificateNumber.trim();
        }
        return "verify/lookup";
    }

    @GetMapping("/{certificateNumber}")
    public String verifyCertificate(@PathVariable String certificateNumber, Model model) {
        Optional<CertificateViewDto> certOpt = certificateService.verifyByCertificateNumber(certificateNumber);
        model.addAttribute("searchedCode", certificateNumber);
        model.addAttribute("valid", certOpt.isPresent());
        certOpt.ifPresent(cert -> model.addAttribute("certificate", cert));
        return "verify/result";
    }
}
