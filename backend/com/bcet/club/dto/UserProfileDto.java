package com.bcet.club.dto;

import com.bcet.club.entity.Department;
import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * Form DTO for editing an authenticated user's profile.
 */
@Data
public class UserProfileDto {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-()\\s]{7,20}$", message = "Please enter a valid phone number")
    private String phone;

    private Department department;

    @Min(value = 1, message = "Year must be between 1 and 4")
    @Max(value = 4, message = "Year must be between 1 and 4")
    private Integer year;

    @Size(max = 10)
    private String section;
    private String employeeId;
}
