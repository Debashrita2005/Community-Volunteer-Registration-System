package com.bcet.club.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Represents a BCET user (Student, Club Head, or Super Admin).
 */
@Entity
@Table(
    name = "users",
    indexes = {
        @Index(name = "idx_bcet_user_email", columnList = "email", unique = true),
        @Index(name = "idx_bcet_user_roll", columnList = "roll_number", unique = true),
        @Index(name = "idx_bcet_user_role", columnList = "role"),
        @Index(name = "idx_bcet_user_dept", columnList = "department"),
        @Index(name = "idx_bcet_user_active", columnList = "active")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = "password")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
    @Column(nullable = false, length = 100)
    private String name;

    @NotBlank(message = "Email is required")
    @Email(message = "Please provide a valid email address")
    @Size(max = 150)
    @Column(nullable = false, unique = true, length = 150)
    private String email;

    @NotBlank(message = "Password is required")
    @Column(nullable = false, length = 255)
    private String password;

    @Size(max = 20, message = "Phone must not exceed 20 characters")
    @Column(length = 20)
    private String phone;

    @Size(max = 40, message = "Roll number must not exceed 40 characters")
    @Column(name = "roll_number", unique = true, length = 40)
    private String rollNumber;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Department department;

    @Min(value = 1, message = "Year must be between 1 and 4")
    @Max(value = 4, message = "Year must be between 1 and 4")
    @Column(name = "academic_year")
    private Integer year;

    @Size(max = 10, message = "Section must not exceed 10 characters")
    @Column(length = 10)
    private String section;

    @NotNull(message = "Role is required")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Role role = Role.STUDENT;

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
        normalize();
    }

    @PreUpdate
    protected void onUpdate() {
        normalize();
    }

    private void normalize() {
        if (this.email != null) {
            this.email = this.email.trim().toLowerCase();
        }
        if (this.rollNumber != null) {
            String trimmed = this.rollNumber.trim().toUpperCase();
            this.rollNumber = trimmed.isEmpty() ? null : trimmed;
        }
    }
}
