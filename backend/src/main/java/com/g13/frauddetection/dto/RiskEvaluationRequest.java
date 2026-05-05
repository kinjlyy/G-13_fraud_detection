package com.g13.frauddetection.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request payload for the POST /api/risk/evaluate endpoint.
 * Used for Postman testing of the risk engine in isolation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RiskEvaluationRequest {

    private Long userId;

    @NotBlank(message = "IP address is required")
    private String ipAddress;

    @NotBlank(message = "User-Agent is required")
    private String userAgent;

    private String email;
}
