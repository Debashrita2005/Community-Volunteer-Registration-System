package com.bcet.club.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Single student attendance row submitted by a Club Head or Super Admin.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceEntryDto {

    @NotNull(message = "Registration ID is required")
    private Long registrationId;

    private String studentName;
    private String rollNumber;
    private String department;
    private boolean present;
}
