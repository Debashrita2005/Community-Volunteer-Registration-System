package com.bcet.club.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Global certificate branding & signatory configuration managed by Super Admin.
 */
@Entity
@Table(name = "certificate_config")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class CertificateConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @NotBlank(message = "College name is required")
    @Size(max = 200)
    @Column(name = "college_name", nullable = false, length = 200)
    private String collegeName;

    @Size(max = 255)
    @Column(name = "college_logo_path", length = 255)
    private String collegeLogoPath;

    @NotBlank(message = "Principal / Director signatory name is required")
    @Size(max = 120)
    @Column(name = "principal_name", nullable = false, length = 120)
    private String principalName;

    @Size(max = 120)
    @Column(name = "principal_title", length = 120)
    private String principalTitle;

    @Size(max = 255)
    @Column(name = "principal_signature_path", length = 255)
    private String principalSignaturePath;

    @NotBlank(message = "Faculty coordinator signatory name is required")
    @Size(max = 120)
    @Column(name = "coordinator_name", nullable = false, length = 120)
    private String coordinatorName;

    @Size(max = 120)
    @Column(name = "coordinator_title", length = 120)
    private String coordinatorTitle;

    @Size(max = 255)
    @Column(name = "coordinator_signature_path", length = 255)
    private String coordinatorSignaturePath;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }
}
