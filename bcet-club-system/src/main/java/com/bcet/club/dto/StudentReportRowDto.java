package com.bcet.club.dto;

import com.bcet.club.entity.Department;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StudentReportRowDto {

    private Long studentId;
    private String name;
    private String rollNumber;
    private String email;
    private Department department;
    private Integer year;
    private String section;
    private boolean active;
    private long registrationsCount;
    private long attendedCount;
    private long certificatesCount;
}
