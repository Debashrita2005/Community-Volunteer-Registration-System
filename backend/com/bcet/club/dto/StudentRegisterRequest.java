package com.bcet.club.dto;

import com.bcet.club.entity.Department;
import jakarta.validation.constraints.*;
import lombok.Data;

/**
 * Form DTO for BCET student self-registration.
 */
@Data
public class StudentRegisterRequest {

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please enter a valid email address")
    @Size(max = 150)
    private String email;

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-()\\s]{7,20}$", message = "Please enter a valid phone number")
    private String phone;

    @NotBlank(message = "College roll number is required")
    @Size(min = 3, max = 40, message = "Roll number must be between 3 and 40 characters")
    private String rollNumber;

    private Department department;

    @Min(value = 1, message = "Year must be between 1 and 4")
    @Max(value = 4, message = "Year must be between 1 and 4")
    private Integer year;

    private String accountType = "STUDENT";

    @Size(max = 10, message = "Section must not exceed 10 characters")
    private String section;

    @NotBlank(message = "Password is required")
    @Size(min = 6, max = 100, message = "Password must be at least 6 characters")
    private String password;

    @NotBlank(message = "Please confirm your password")
    private String confirmPassword;

    @jakarta.validation.constraints.Min(value = 16, message = "Age must be at least 16")
    @jakarta.validation.constraints.Max(value = 100, message = "Age must be at most 100")
    private Integer age;

    @Size(max = 255, message = "Address must not exceed 255 characters")
    private String address;

    @Size(max = 300, message = "Skills must not exceed 300 characters")
    private String skills;

    @Size(max = 300, message = "Interests must not exceed 300 characters")
    private String interests;

    @Size(max = 200, message = "Availability must not exceed 200 characters")
    private String availability;
}
