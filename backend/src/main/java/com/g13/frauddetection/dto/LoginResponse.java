package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {

    public enum Status {
        SUCCESS,
        MFA_REQUIRED,
        BLOCKED,
        INVALID_CREDENTIALS
    }

    private Status status;
    private String message;
    private Double riskScore;
    private String token; // placeholder for JWT in Part 2
}
