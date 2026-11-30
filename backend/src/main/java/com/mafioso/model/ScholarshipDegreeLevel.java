package com.mafioso.model;

import java.util.Locale;

/**
 * Eligible degree scope for UK scholarships.
 */
public enum ScholarshipDegreeLevel {
    BSC,
    MSC,
    BOTH;

    public static ScholarshipDegreeLevel fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Scholarship degree level must not be empty.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (ScholarshipDegreeLevel value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Degree level must be BSC, MSC, or BOTH.");
    }
}
