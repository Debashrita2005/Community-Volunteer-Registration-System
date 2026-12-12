package com.community.volunteer.dto;

import com.community.volunteer.entity.EventCategory;
import com.community.volunteer.entity.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Row model for the Admin Event-wise Report and CSV export.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventReportRowDto {

    private Long eventId;
    private String name;
    private EventCategory category;
    private LocalDate date;
    private EventStatus status;
    private String coordinatorName;
    private int maxCapacity;
    private long totalRegistrations;
    private long approvedRegistrations;
    private long presentCount;
    private double totalHoursLogged;
}
