package com.community.volunteer.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

/**
 * Represents an earned volunteer participation certificate for a completed event.
 */
@Entity
@Table(
    name = "certificates",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_cert_number", columnNames = {"certificate_number"}),
        @UniqueConstraint(name = "uk_cert_volunteer_event", columnNames = {"volunteer_id", "event_id"})
    },
    indexes = {
        @Index(name = "idx_cert_volunteer", columnList = "volunteer_id"),
        @Index(name = "idx_cert_event", columnList = "event_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = {"volunteer", "event"})
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull(message = "Volunteer is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "volunteer_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cert_volunteer"))
    private User volunteer;

    @NotNull(message = "Event is required")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false, foreignKey = @ForeignKey(name = "fk_cert_event"))
    private Event event;

    @NotBlank(message = "Certificate number is required")
    @Column(name = "certificate_number", nullable = false, unique = true, length = 60)
    private String certificateNumber;

    @NotNull(message = "Issued date is required")
    @Column(name = "issued_date", nullable = false)
    private LocalDate issuedDate;

    @NotNull(message = "Hours are required")
    @DecimalMin(value = "0.0", message = "Hours cannot be negative")
    @Column(nullable = false)
    private Double hours;

    @PrePersist
    protected void onCreate() {
        if (this.issuedDate == null) {
            this.issuedDate = LocalDate.now();
        }
    }
}
