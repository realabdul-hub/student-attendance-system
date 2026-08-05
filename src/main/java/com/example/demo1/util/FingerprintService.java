package com.example.demo1.util;

public final class FingerprintService {

    private FingerprintService() {
    }

    /** Simulated fingerprint matching. A real integration would call the OS biometric API. */
    public static boolean verify(String registeredId, String providedId) {
        if (registeredId == null || providedId == null) {
            return false;
        }
        return registeredId.trim().equals(providedId.trim());
    }

    /** Returns the id that would currently be "on the scanner" (demo helper). */
    public static String currentScanId() {
        return "1234";
    }
}
