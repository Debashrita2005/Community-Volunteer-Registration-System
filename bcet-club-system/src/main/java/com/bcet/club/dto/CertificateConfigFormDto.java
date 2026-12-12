package com.bcet.club.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Form DTO for Super Admin certificate template and signatory settings.
 */
@Data
public class CertificateConfigFormDto {

    @NotBlank(message = "College name is required")
    @Size(max = 200, message = "College name must not exceed 200 characters")
    private String collegeName;

    private String collegeLogoPath;

    @NotBlank(message = "Principal / Director signatory name is required")
    @Size(max = 120, message = "Principal name must not exceed 120 characters")
    private String principalName;

    @Size(max = 120, message = "Principal title must not exceed 120 characters")
    private String principalTitle;

    private String principalSignaturePath;

    @NotBlank(message = "Faculty coordinator signatory name is required")
    @Size(max = 120, message = "Coordinator name must not exceed 120 characters")
    private String coordinatorName;

    @Size(max = 120, message = "Coordinator title must not exceed 120 characters")
    private String coordinatorTitle;

    private String coordinatorSignaturePath;
}
