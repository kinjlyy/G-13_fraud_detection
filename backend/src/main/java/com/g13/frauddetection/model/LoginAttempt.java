package com.g13.frauddetection.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "login_attempts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "ip_address", nullable = false, length = 45)
    private String ipAddress;

    @Column(name = "user_agent", columnDefinition = "TEXT")
    private String userAgent;

    @Column(length = 100)
    private String country;

    @Column(length = 100)
    private String city;

    private Double latitude;

    private Double longitude;

    @Column(name = "device_type", length = 100)
    private String deviceType;

    @Column(length = 100)
    private String browser;

    private LocalDateTime timestamp;

    @Column(name = "risk_score")
    @Builder.Default
    private Double riskScore = 0.0;

    @Column(name = "action_taken", length = 50)
    @Builder.Default
    private String actionTaken = "ALLOWED";

    @Column(name = "risk_reasons", columnDefinition = "TEXT")
    private String riskReasons;

    @PrePersist
    protected void onCreate() {
        this.timestamp = LocalDateTime.now();
    }
}
