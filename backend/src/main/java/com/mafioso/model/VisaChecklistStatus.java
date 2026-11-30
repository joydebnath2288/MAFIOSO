package com.mafioso.model;

import java.util.Locale;

/**
 * Completion and verification status for application-linked UK Student Visa checklist items.
 */
public enum VisaChecklistStatus {
    PENDING,
    IN_PROGRESS,
    SUBMITTED,
    VERIFIED,
    NOT_APPLICABLE;

    public boolean isStudentAllowedTarget() {
        return this == PENDING || this == IN_PROGRESS || this == SUBMITTED;
    }

    public static VisaChecklistStatus fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Checklist item status must not be empty.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (VisaChecklistStatus value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException(
                "Status must be PENDING, IN_PROGRESS, SUBMITTED, VERIFIED, or NOT_APPLICABLE.");
    }
}
