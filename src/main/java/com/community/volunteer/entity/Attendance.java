package com.community.volunteer.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Records attendance and completed hours for an approved registration.
 */
@Entity
@Table(
    name = "attendance",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_attendance_registration", columnNames = {"registration_id"})
    },
    indexes = {
        @Index(name = "idx_att_marked_by", columnList = "marked_by_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = {"registration", "markedBy"})
public class Attendance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull(message = "Registration is required")
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registration_id", nullable = false, foreignKey = @ForeignKey(name = "fk_att_registration"))
    private Registration registration;

    @Column(nullable = false)
    private boolean present;

    @NotNull(message = "Hours completed is required")
    @DecimalMin(value = "0.0", message = "Hours completed cannot be negative")
    @Column(name = "hours_completed", nullable = false)
    @Builder.Default
    private Double hoursCompleted = 0.0;

    @NotNull(message = "Marked-by user is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marked_by_id", nullable = false, foreignKey = @ForeignKey(name = "fk_att_marked_by"))
    private User markedBy;

    @Column(name = "marked_at", nullable = false)
    private LocalDateTime markedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.markedAt = LocalDateTime.now();
        if (!this.present) {
            this.hoursCompleted = 0.0;
        }
    }
}
