package com.community.volunteer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Row model for the Admin Volunteer Participation Report and CSV export.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class VolunteerReportRowDto {

    private Long volunteerId;
    private String name;
    private String email;
    private String phone;
    private boolean active;
    private long totalRegistrations;
    private long approvedRegistrations;
    private long attendedEvents;
    private double totalVerifiedHours;
}
