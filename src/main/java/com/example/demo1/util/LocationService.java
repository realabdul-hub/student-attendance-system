package com.example.demo1.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class LocationService {

    /** Simulated campus GPS coordinates. In a real build this would use a GPS/USB module. */
    private static final double CAMPUS_LAT = 12.9716;
    private static final double CAMPUS_LNG = 77.5946;

    private LocationService() {
    }

    public static String currentLocation() {
        return String.format("%.4f° N, %.4f° E | Campus GPS (simulated)", CAMPUS_LAT, CAMPUS_LNG);
    }

    public static String currentLocationWithTime() {
        return currentLocation() + " @ " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
    }
}
