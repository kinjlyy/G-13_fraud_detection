package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MapDataPoint {
    private Long id;
    private Double latitude;
    private Double longitude;
    private String actionTaken;
    private String ipAddress;
    private String country;
    private String city;
    private Double riskScore;
    private String riskReasons;
    private String timestamp;
}
