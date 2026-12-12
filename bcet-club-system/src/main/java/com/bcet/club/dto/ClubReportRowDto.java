package com.bcet.club.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClubReportRowDto {

    private Long clubId;
    private String clubName;
    private String clubCode;
    private boolean active;
    private long eventsCount;
    private long registrationsCount;
    private long presentCount;
    private long certificatesCount;
}
