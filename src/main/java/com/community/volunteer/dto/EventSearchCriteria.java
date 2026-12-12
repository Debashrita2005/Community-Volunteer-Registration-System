package com.community.volunteer.dto;

import com.community.volunteer.entity.EventCategory;
import com.community.volunteer.entity.EventStatus;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

/**
 * Filter criteria for searching and paginating events.
 */
@Data
public class EventSearchCriteria {

    private String keyword;
    private EventCategory category;
    private String location;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fromDate;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate toDate;

    private EventStatus status;
    private boolean availableOnly;
}
