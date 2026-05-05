package com.g13.frauddetection.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "admin_config")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "max_failed_attempts")
    @Builder.Default
    private Integer maxFailedAttempts = 5;

    @Column(name = "velocity_window_seconds")
    @Builder.Default
    private Integer velocityWindowSeconds = 60;

    @Column(name = "flagged_countries", length = 1000)
    private String flaggedCountries;

    @Column(name = "impossible_travel_enabled")
    @Builder.Default
    private Boolean impossibleTravelEnabled = true;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }
}
