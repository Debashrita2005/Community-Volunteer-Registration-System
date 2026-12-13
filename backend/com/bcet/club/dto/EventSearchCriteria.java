package com.bcet.club.dto;

import com.bcet.club.entity.EventCategory;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Filter criteria for club/public event discovery.
 */
@Data
public class EventSearchCriteria {

    private String keyword;
    private String location;
    private Long clubId;
    private EventCategory category;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate filterDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    private boolean availableOnly;
}
