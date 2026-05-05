package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AttemptRecord {
    private Long id;
    private String timestamp;
    private String userEmail;
    private String ipAddress;
    private String country;
    private String city;
    private String deviceType;
    private String browser;
    private Double riskScore;
    private String actionTaken;
    private String riskReasons;
    private Double latitude;
    private Double longitude;
}
