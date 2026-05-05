package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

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
    private String token;

    // MFA flow
    private String sessionToken;

    // User info (for dashboard)
    private String userName;
    private String lastLoginCity;
    private String lastLoginCountry;

    // Block info
    private String blockedUntil;
    private List<String> reasons;
}
