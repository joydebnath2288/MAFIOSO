package com.mafioso.model;

import java.util.Locale;

/**
 * Delivery mode for student-consultant advisory sessions.
 */
public enum ConsultationMode {
    ONLINE,
    IN_PERSON;

    public static ConsultationMode fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Consultation mode must not be empty.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (ConsultationMode value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Consultation mode must be ONLINE or IN_PERSON.");
    }
}
