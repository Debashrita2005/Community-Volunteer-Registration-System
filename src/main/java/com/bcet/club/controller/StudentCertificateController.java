package com.bcet.club.controller;

import com.bcet.club.dto.CertificateViewDto;
import com.bcet.club.security.CustomUserDetails;
import com.bcet.club.service.CertificateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Student controller for viewing and downloading earned BCET event certificates.
 */
@Controller
@RequestMapping("/student/certificates")
@RequiredArgsConstructor
public class StudentCertificateController {

    private final CertificateService certificateService;

    @GetMapping
    public String myCertificates(@AuthenticationPrincipal CustomUserDetails principal, Model model) {
        model.addAttribute("certificates", certificateService.getStudentCertificates(principal.getId()));
        return "student/certificates";
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadCertificate(
            @PathVariable Long id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        CertificateViewDto cert = certificateService.getCertificateForDownload(id, principal.getId(), false);
        byte[] pdf = certificateService.generateCertificatePdf(id, principal.getId(), false);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + cert.getCertificateNumber() + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }
}
