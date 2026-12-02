package com.donornexa.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.time.LocalDateTime;

/**
 * System configuration settings table for dynamic runtime application settings,
 * including configurable donor cooldown intervals as mandated by the official CEP.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(
    name = "system_settings",
    uniqueConstraints = {
        @UniqueConstraint(name = "uk_settings_key", columnNames = {"setting_key"})
    },
    indexes = {
        @Index(name = "idx_settings_key", columnList = "setting_key")
    }
)
public class Setting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Setting key is required")
    @Size(max = 100, message = "Setting key must not exceed 100 characters")
    @Column(name = "setting_key", nullable = false, unique = true, length = 100)
    private String settingKey;

    @NotBlank(message = "Setting value is required")
    @Size(max = 255, message = "Setting value must not exceed 255 characters")
    @Column(name = "setting_value", nullable = false, length = 255)
    private String settingValue;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    public void prePersist() {
        this.updatedAt = LocalDateTime.now();
    }
}
