package com.bcet.club.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

/**
 * Participation certificate issued to a student who attended a completed event.
 */
@Entity
@Table(
    name = "certificates",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_bcet_cert_number", columnNames = {"certificate_number"}),
        @UniqueConstraint(name = "uk_bcet_cert_verification", columnNames = {"verification_code"}),
        @UniqueConstraint(name = "uk_bcet_cert_student_event", columnNames = {"student_id", "event_id"})
    },
    indexes = {
        @Index(name = "idx_bcet_cert_student", columnList = "student_id"),
        @Index(name = "idx_bcet_cert_event", columnList = "event_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = {"student", "event"})
public class Certificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bcet_cert_student"))
    private User student;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false, foreignKey = @ForeignKey(name = "fk_bcet_cert_event"))
    private Event event;

    @NotBlank
    @Column(name = "certificate_number", nullable = false, unique = true, length = 60)
    private String certificateNumber;

    @NotNull
    @Column(name = "issued_date", nullable = false)
    private LocalDate issuedDate;

    @NotBlank
    @Column(name = "verification_code", nullable = false, unique = true, length = 64)
    private String verificationCode;

    @PrePersist
    protected void onCreate() {
        if (this.issuedDate == null) {
            this.issuedDate = LocalDate.now();
        }
    }
}
