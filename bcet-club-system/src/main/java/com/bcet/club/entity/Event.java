package com.bcet.club.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Represents an event hosted by a BCET club.
 */
@Entity
@Table(
    name = "events",
    indexes = {
        @Index(name = "idx_bcet_event_club", columnList = "club_id"),
        @Index(name = "idx_bcet_event_date_from", columnList = "event_date_from"),
        @Index(name = "idx_bcet_event_category", columnList = "category"),
        @Index(name = "idx_bcet_event_status", columnList = "status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = {"club", "createdBy"})
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "Event name is required")
    @Size(min = 3, max = 150, message = "Event name must be between 3 and 150 characters")
    @Column(nullable = false, length = 150)
    private String title;

    @Size(max = 3000, message = "Description must not exceed 3000 characters")
    @Column(columnDefinition = "TEXT")
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "club_id", foreignKey = @ForeignKey(name = "fk_event_club"))
    private Club club;

    @NotNull(message = "Category is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    @Builder.Default
    private EventCategory category = EventCategory.OTHER;

    @NotNull(message = "From date is required")
    @Column(name = "event_date_from", nullable = false)
    private LocalDate dateFrom;

    @NotNull(message = "To date is required")
    @Column(name = "event_date_to", nullable = false)
    private LocalDate dateTo;

    @NotNull(message = "Start time is required")
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @NotNull(message = "End time is required")
    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @NotBlank(message = "Venue is required")
    @Size(max = 200, message = "Venue must not exceed 200 characters")
    @Column(nullable = false, length = 200)
    private String venue;

    @NotNull(message = "Max capacity is required")
    @Min(value = 1, message = "Capacity must be at least 1")
    @Max(value = 5000, message = "Capacity cannot exceed 5000")
    @Column(name = "max_capacity", nullable = false)
    private Integer maxCapacity;

    @NotNull(message = "Registration deadline is required")
    @Column(name = "registration_deadline", nullable = false)
    private LocalDateTime registrationDeadline;

    @Size(max = 255)
    @Column(name = "poster_path", length = 255)
    private String posterPath;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EventStatus status = EventStatus.UPCOMING;

    @Column(name = "certificate_enabled", nullable = false)
    @Builder.Default
    private boolean certificateEnabled = true;

    @Column(name = "auto_approve", nullable = false)
    @Builder.Default
    private boolean autoApprove = false;

    @Column(name = "event_mode", nullable = false, columnDefinition = "VARCHAR(20) DEFAULT 'OFFLINE'")
    @Builder.Default
    private String eventMode = "OFFLINE";

    @Size(max = 500)
    @Column(name = "registration_link", length = 500)
    private String registrationLink;

    @Column(name = "qr_checkin_token", length = 64)
    private String qrCheckInToken;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by_id", foreignKey = @ForeignKey(name = "fk_event_created_by"))
    private User createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.qrCheckInToken == null || this.qrCheckInToken.isBlank()) {
            this.qrCheckInToken = java.util.UUID.randomUUID().toString();
        }
    }
}
