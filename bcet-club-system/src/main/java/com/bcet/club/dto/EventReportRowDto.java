package com.bcet.club.dto;

import com.bcet.club.entity.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventReportRowDto {

    private Long eventId;
    private String title;
    private String clubName;
    private LocalDate date;
    private LocalDate dateTo;
    private EventStatus status;
    private Integer maxCapacity;
    private long pendingCount;
    private long approvedCount;
    private long presentCount;
    private long certificatesCount;
}
