package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AdminStatsResponse {
    private long totalLoginsToday;
    private long suspiciousAttempts;
    private long blockedIps;
    private long activeThreats;
}
