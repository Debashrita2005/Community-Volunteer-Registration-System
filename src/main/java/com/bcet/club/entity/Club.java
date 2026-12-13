package com.bcet.club.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Represents a registered BCET campus club (e.g. Robonixx, GDG on BCET, Cyber Cell, Code Vision, NSS).
 */
@Entity
@Table(
    name = "clubs",
    indexes = {
        @Index(name = "idx_club_name", columnList = "name", unique = true),
        @Index(name = "idx_club_code", columnList = "code", unique = true),
        @Index(name = "idx_club_active", columnList = "active")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Club {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "Club name is required")
    @Size(min = 2, max = 100, message = "Club name must be between 2 and 100 characters")
    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @NotBlank(message = "Club short code is required")
    @Size(min = 2, max = 12, message = "Club code must be between 2 and 12 characters")
    @Column(nullable = false, unique = true, length = 12)
    private String code;

    @NotBlank(message = "Club description is required")
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Size(max = 255)
    @Column(name = "logo_path", length = 255)
    private String logoPath;

    @Email(message = "Contact email must be valid")
    @Size(max = 150)
    @Column(name = "contact_email", length = 150)
    private String contactEmail;

    @Column(nullable = false)
    @Builder.Default
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.code != null) {
            this.code = this.code.trim().toUpperCase();
        }
    }
}
