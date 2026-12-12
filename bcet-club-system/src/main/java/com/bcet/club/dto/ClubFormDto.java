package com.bcet.club.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Form DTO for Super Admin club creation and editing.
 */
@Data
public class ClubFormDto {

    private Long id;

    @NotBlank(message = "Club name is required")
    @Size(min = 2, max = 100, message = "Club name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Club short code is required")
    @Size(min = 2, max = 12, message = "Club code must be between 2 and 12 characters")
    private String code;

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @Email(message = "Contact email must be valid")
    @Size(max = 150)
    private String contactEmail;

    private String existingLogoPath;
    private boolean active = true;
}
