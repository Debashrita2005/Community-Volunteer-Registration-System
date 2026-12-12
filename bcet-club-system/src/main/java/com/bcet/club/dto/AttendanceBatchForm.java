package com.bcet.club.dto;

import jakarta.validation.Valid;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * Batch form wrapper for submitting attendance across approved event participants.
 */
@Data
public class AttendanceBatchForm {

    @Valid
    private List<AttendanceEntryDto> entries = new ArrayList<>();
}
