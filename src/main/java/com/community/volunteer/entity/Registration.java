package com.community.volunteer.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Represents a volunteer's registration for a specific event.
 */
@Entity
@Table(
    name = "registrations",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_volunteer_event", columnNames = {"volunteer_id", "event_id"})
    },
    indexes = {
        @Index(name = "idx_reg_volunteer", columnList = "volunteer_id"),
        @Index(name = "idx_reg_event", columnList = "event_id"),
        @Index(name = "idx_reg_status", columnList = "status")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = {"volunteer", "event", "attendance"})
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull(message = "Volunteer is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "volunteer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reg_volunteer"))
    private User volunteer;

    @NotNull(message = "Event is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false, foreignKey = @ForeignKey(name = "fk_reg_event"))
    private Event event;

    @NotNull(message = "Registration status is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private RegistrationStatus status = RegistrationStatus.PENDING;

    @Column(name = "registered_at", nullable = false, updatable = false)
    private LocalDateTime registeredAt;

    @OneToOne(mappedBy = "registration", fetch = FetchType.LAZY)
    private Attendance attendance;

    @PrePersist
    protected void onCreate() {
        if (this.registeredAt == null) {
            this.registeredAt = LocalDateTime.now();
        }
    }
}
