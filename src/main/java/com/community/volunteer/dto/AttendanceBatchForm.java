package com.community.volunteer.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Batch form wrapper for submitting attendance across all approved volunteers in an event.
 */
@Data
public class AttendanceBatchForm {

    @Valid
    private List<AttendanceEntryDto> entries = new ArrayList<>();
}
