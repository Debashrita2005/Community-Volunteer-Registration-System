package com.community.volunteer.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Single volunteer attendance entry submitted by a coordinator.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceEntryDto {

    @NotNull(message = "Registration ID is required")
    private Long registrationId;

    private String volunteerName;
    private String volunteerEmail;
    private boolean present;

    @DecimalMin(value = "0.0", message = "Hours cannot be negative")
    @DecimalMax(value = "24.0", message = "Hours cannot exceed 24")
    private Double hoursCompleted;
}
