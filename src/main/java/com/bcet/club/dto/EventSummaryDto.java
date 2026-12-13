package com.bcet.club.dto;

import com.bcet.club.entity.Event;
import com.bcet.club.entity.EventCategory;
import com.bcet.club.entity.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * View projection for an Event including date range, club info, and computed seat availability.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventSummaryDto {

    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private Long id;
    private String title;
    private String description;
    private Long clubId;
    private String clubName;
    private String clubCode;
    private boolean clubActive;
    private EventCategory category;
    private LocalDate dateFrom;
    private LocalDate dateTo;
    private LocalTime startTime;
    private LocalTime endTime;
    private String venue;
    private Integer maxCapacity;
    private LocalDateTime registrationDeadline;
    private String posterPath;
    private EventStatus status;
    private boolean certificateEnabled;
    private boolean autoApprove;
    private String eventMode;
    private String registrationLink;
    private String qrCheckInToken;
    private long activeRegistrations;
    private long availableSlots;
    private boolean hasAnyRegistrations;

    public String getFormattedDates() {
        if (dateFrom == null) {
            return "";
        }
        if (dateTo == null || dateFrom.equals(dateTo)) {
            return dateFrom.format(SHORT_DATE);
        }
        return dateFrom.format(SHORT_DATE) + " - " + dateTo.format(SHORT_DATE);
    }

    public boolean isFull() {
        return availableSlots <= 0;
    }

    public boolean isPast() {
        LocalDate effectiveEnd = dateTo != null ? dateTo : dateFrom;
        return effectiveEnd != null && endTime != null
                && LocalDateTime.of(effectiveEnd, endTime).isBefore(LocalDateTime.now());
    }

    public boolean isDeadlinePassed() {
        return registrationDeadline != null && LocalDateTime.now().isAfter(registrationDeadline);
    }

    public boolean isRegistrable() {
        return clubActive
                && status == EventStatus.UPCOMING
                && !isPast()
                && !isDeadlinePassed()
                && !isFull();
    }

    public static EventSummaryDto from(Event event, long activeRegistrations, boolean hasAnyRegistrations) {
        long remaining = Math.max(0L, event.getMaxCapacity() - activeRegistrations);
        var club = event.getClub();
        return EventSummaryDto.builder()
                .id(event.getId())
                .title(event.getTitle())
                .description(event.getDescription())
                .clubId(club != null ? club.getId() : null)
                .clubName(club != null ? club.getName() : "Independent Campus Event")
                .clubCode(club != null ? club.getCode() : "BCET")
                .clubActive(club == null || club.isActive())
                .category(event.getCategory())
                .dateFrom(event.getDateFrom())
                .dateTo(event.getDateTo())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .venue(event.getVenue())
                .maxCapacity(event.getMaxCapacity())
                .registrationDeadline(event.getRegistrationDeadline())
                .posterPath(event.getPosterPath())
                .status(event.getStatus())
                .certificateEnabled(event.isCertificateEnabled())
                .autoApprove(event.isAutoApprove())
                .eventMode(event.getEventMode() != null ? event.getEventMode() : "OFFLINE")
                .registrationLink(event.getRegistrationLink())
                .qrCheckInToken(event.getQrCheckInToken())
                .activeRegistrations(activeRegistrations)
                .availableSlots(remaining)
                .hasAnyRegistrations(hasAnyRegistrations)
                .build();
    }
}
