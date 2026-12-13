package com.bcet.club.dto;

import com.bcet.club.entity.Club;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Read-only view projection for a BCET club, its Club Heads, and hosted event count.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ClubSummaryDto {

    private Long id;
    private String name;
    private String code;
    private String description;
    private String logoPath;
    private String contactEmail;
    private boolean active;
    private LocalDateTime createdAt;
    private List<String> clubHeadNames;
    private long eventCount;

    public boolean hasEvents() {
        return eventCount > 0;
    }

    public static ClubSummaryDto from(Club club, List<String> clubHeadNames, long eventCount) {
        return ClubSummaryDto.builder()
                .id(club.getId())
                .name(club.getName())
                .code(club.getCode())
                .description(club.getDescription())
                .logoPath(club.getLogoPath())
                .contactEmail(club.getContactEmail())
                .active(club.isActive())
                .createdAt(club.getCreatedAt())
                .clubHeadNames(clubHeadNames)
                .eventCount(eventCount)
                .build();
    }
}
