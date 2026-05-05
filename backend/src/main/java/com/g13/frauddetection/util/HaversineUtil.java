package com.g13.frauddetection.util;

/**
 * Haversine formula implementation.
 * Calculates the great-circle distance between two points on Earth
 * given their latitude and longitude in degrees.
 *
 * Used by the Risk Engine for Impossible Travel detection:
 * If a user logged in from Point A, then from Point B within 3 hours,
 * and the distance > 500km → flag as impossible travel.
 */
public final class HaversineUtil {

    private static final double EARTH_RADIUS_KM = 6371.0;

    private HaversineUtil() {
        // Utility class — no instantiation
    }

    /**
     * Calculate distance in kilometers between two lat/lng points.
     *
     * @param lat1 Latitude of point 1 (degrees)
     * @param lon1 Longitude of point 1 (degrees)
     * @param lat2 Latitude of point 2 (degrees)
     * @param lon2 Longitude of point 2 (degrees)
     * @return Distance in kilometers
     */
    public static double calculateDistance(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);

        double radLat1 = Math.toRadians(lat1);
        double radLat2 = Math.toRadians(lat2);

        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                 + Math.cos(radLat1) * Math.cos(radLat2)
                 * Math.sin(dLon / 2) * Math.sin(dLon / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        return EARTH_RADIUS_KM * c;
    }

    /**
     * Check if travel between two points in the given time window is impossible.
     *
     * @param lat1        Latitude of previous login
     * @param lon1        Longitude of previous login
     * @param lat2        Latitude of current login
     * @param lon2        Longitude of current login
     * @param hoursApart  Time difference in hours between the two logins
     * @return true if the travel is physically impossible (>500km in <3 hours)
     */
    public static boolean isImpossibleTravel(double lat1, double lon1,
                                              double lat2, double lon2,
                                              double hoursApart) {
        double distance = calculateDistance(lat1, lon1, lat2, lon2);
        // 500km+ distance in under 3 hours = impossible
        return distance > 500.0 && hoursApart < 3.0;
    }

    /**
     * Get the distance formatted as a readable string.
     */
    public static String formatDistance(double lat1, double lon1, double lat2, double lon2) {
        double distance = calculateDistance(lat1, lon1, lat2, lon2);
        if (distance < 1) {
            return String.format("%.0f meters", distance * 1000);
        }
        return String.format("%.1f km", distance);
    }
}
