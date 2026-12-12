package com.community.volunteer.dto;

import com.community.volunteer.entity.Event;
import com.community.volunteer.entity.EventCategory;
import com.community.volunteer.entity.EventStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Read-only view projection for an Event including computed slot availability.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventSummaryDto {

    private Long id;
    private String name;
    private String description;
    private EventCategory category;
    private LocalDate date;
    private LocalTime startTime;
    private LocalTime endTime;
    private String location;
    private Integer maxCapacity;
    private EventStatus status;
    private String coordinatorName;
    private Long coordinatorId;
    private Double durationHours;
    private long registeredCount;
    private long availableSlots;
    private boolean hasAnyRegistrations;

    public boolean isFull() {
        return availableSlots <= 0;
    }

    public boolean isPast() {
        return date != null && date.isBefore(LocalDate.now());
    }

    public boolean isRegistrable() {
        return status == EventStatus.UPCOMING && !isPast() && !isFull();
    }

    public static EventSummaryDto from(Event event, long activeRegistrations, boolean hasAnyRegistrations) {
        long remaining = Math.max(0, event.getMaxCapacity() - activeRegistrations);
        return EventSummaryDto.builder()
                .id(event.getId())
                .name(event.getName())
                .description(event.getDescription())
                .category(event.getCategory())
                .date(event.getDate())
                .startTime(event.getStartTime())
                .endTime(event.getEndTime())
                .location(event.getLocation())
                .maxCapacity(event.getMaxCapacity())
                .status(event.getStatus())
                .coordinatorName(event.getCoordinator() != null ? event.getCoordinator().getName() : "Unassigned")
                .coordinatorId(event.getCoordinator() != null ? event.getCoordinator().getId() : null)
                .durationHours(event.getDurationHours())
                .registeredCount(activeRegistrations)
                .availableSlots(remaining)
                .hasAnyRegistrations(hasAnyRegistrations)
                .build();
    }
}
