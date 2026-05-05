package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeviceInfo {
    private String deviceType;  // e.g., "Computer", "Mobile", "Tablet"
    private String browser;     // e.g., "Chrome 120"
    private String os;          // e.g., "Windows 10"
    private String fingerprint; // combined hash for device identification
}
