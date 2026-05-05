package com.g13.frauddetection.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GeoLocationData {
    private String ip;
    private String country;
    private String city;
    private String region;
    private Double latitude;
    private Double longitude;
    private String timezone;
    private String org; // ISP / organization

    /**
     * Parse the "loc" field from ipinfo.io (format: "lat,lng")
     */
    public static GeoLocationData fromIpInfoResponse(String ip, String country, String city,
                                                      String region, String loc,
                                                      String timezone, String org) {
        Double lat = null;
        Double lng = null;
        if (loc != null && loc.contains(",")) {
            String[] parts = loc.split(",");
            lat = Double.parseDouble(parts[0]);
            lng = Double.parseDouble(parts[1]);
        }
        return GeoLocationData.builder()
                .ip(ip)
                .country(country)
                .city(city)
                .region(region)
                .latitude(lat)
                .longitude(lng)
                .timezone(timezone)
                .org(org)
                .build();
    }
}
