package com.bcet.club.dto;

import com.bcet.club.entity.Department;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * View model for the BCET Student Dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentDashboardDto {

    private String studentName;
    private String studentEmail;
    private String rollNumber;
    private Department department;
    private Integer year;
    private String section;

    private long attendedCount;
    private long upcomingCount;
    private long certificatesCount;

    private List<RegistrationViewDto> upcomingRegistrations;
    private List<RegistrationViewDto> pastRegistrations;
}
