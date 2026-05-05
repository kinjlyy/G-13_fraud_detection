package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AdminConfigRequest {
    private int maxFailedAttempts;
    private int velocityWindowSeconds;
    private String flaggedCountries;
    private boolean impossibleTravelEnabled;
}
