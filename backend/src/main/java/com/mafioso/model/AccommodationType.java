package com.mafioso.model;

import java.util.Locale;

/**
 * Housing categories for UK student accommodation guidance entries.
 */
public enum AccommodationType {
    UNIVERSITY_HALLS,
    PRIVATE_PBSA,
    SHARED_HOUSING,
    GENERAL_GUIDE;

    public static AccommodationType fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Accommodation type must not be empty.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (AccommodationType value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException(
                "Accommodation type must be UNIVERSITY_HALLS, PRIVATE_PBSA, SHARED_HOUSING, or GENERAL_GUIDE.");
    }
}
