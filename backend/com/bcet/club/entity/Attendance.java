package com.bcet.club.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Tracks attendance for an approved event registration.
 */
@Entity
@Table(
    name = "attendance",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bcet_att_reg", columnNames = {"registration_id"})
    },
    indexes = {
        @Index(name = "idx_bcet_att_marked_by", columnList = "marked_by_id")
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

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "registration_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bcet_att_reg"))
    private Registration registration;

    @Column(nullable = false)
    private boolean present;

    @jakarta.validation.constraints.Min(0)
    @Column(nullable = false)
    @Builder.Default
    private int hoursCompleted = 0;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "marked_by_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bcet_att_marked_by"))
    private User markedBy;

    @Column(name = "marked_at", nullable = false)
    private LocalDateTime markedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.markedAt = LocalDateTime.now();
    }
}
