package com.mafioso.model;

import java.util.Locale;

/**
 * Lifecycle status for scheduled advisory consultations.
 */
public enum ConsultationStatus {
    REQUESTED,
    CONFIRMED,
    RESCHEDULED,
    COMPLETED,
    CANCELLED;

    public boolean canStudentCancel() {
        return this == REQUESTED || this == CONFIRMED || this == RESCHEDULED;
    }

    public static ConsultationStatus fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Consultation status must not be empty.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (ConsultationStatus value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException(
                "Consultation status must be REQUESTED, CONFIRMED, RESCHEDULED, COMPLETED, or CANCELLED.");
    }
}
