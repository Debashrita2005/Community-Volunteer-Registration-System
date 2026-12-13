package com.bcet.club.dto;

import com.bcet.club.entity.EventCategory;
import com.bcet.club.entity.EventStatus;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Form DTO for hosting, creating, or editing a BCET club event.
 */
@Data
public class EventFormDto {

    private Long id;

    @NotBlank(message = "Event name is required")
    @Size(min = 3, max = 150, message = "Event name must be between 3 and 150 characters")
    private String title;

    @Size(max = 3000, message = "Short description must not exceed 3000 characters")
    private String description;

    @NotNull(message = "Club is required")
    private Long clubId;

    private EventCategory category = EventCategory.OTHER;

    @NotNull(message = "From date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateFrom;

    @NotNull(message = "To date is required")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate dateTo;

    @NotNull(message = "Start time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @NotBlank(message = "Venue is required")
    @Size(max = 200, message = "Venue must not exceed 200 characters")
    private String venue;

    @NotNull(message = "Maximum participants is required")
    @Min(value = 1, message = "Maximum participants must be at least 1")
    @Max(value = 5000, message = "Maximum participants cannot exceed 5000")
    private Integer maxCapacity;

    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    private LocalDateTime registrationDeadline;

    private String existingPosterPath;

    private EventStatus status = EventStatus.UPCOMING;

    private boolean certificateEnabled = true;
    private boolean autoApprove = true;

    private String eventMode = "OFFLINE";

    @Size(max = 500, message = "Registration link must not exceed 500 characters")
    private String registrationLink;
}
