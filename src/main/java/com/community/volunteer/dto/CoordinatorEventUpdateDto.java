package com.community.volunteer.dto;

import com.community.volunteer.entity.EventStatus;
import jakarta.validation.constraints.*;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalTime;

/**
 * Form DTO allowing an assigned coordinator to update event logistics and progress status.
 */
@Data
public class CoordinatorEventUpdateDto {

    @NotBlank(message = "Description is required")
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    private String description;

    @NotBlank(message = "Location is required")
    @Size(max = 255, message = "Location must not exceed 255 characters")
    private String location;

    @NotNull(message = "Start time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @NotNull(message = "Duration hours is required")
    @DecimalMin(value = "0.5", message = "Duration must be at least 0.5 hours")
    @DecimalMax(value = "24.0", message = "Duration cannot exceed 24 hours")
    private Double durationHours;

    @NotNull(message = "Event status is required")
    private EventStatus status;
}
