package com.bcet.club.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ProposalRequestDto {

    // Club formation
    private String clubName;
    private String clubCode;
    private String clubDescription;
    private String contactEmail;

    // Event request
    private Long clubId; // null => Independent event
    private String eventTitle;
    private String eventDescription;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFrom;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateTo;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    private String venue;
    private Integer maxCapacity;
}
