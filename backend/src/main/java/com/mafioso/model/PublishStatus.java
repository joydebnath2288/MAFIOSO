package com.mafioso.model;

import java.util.Locale;

/**
 * Publication status for admin-managed UK study catalog and guidance records.
 */
public enum PublishStatus {
    ACTIVE,
    INACTIVE;

    public static PublishStatus fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Status must not be empty.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (PublishStatus value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Status must be ACTIVE or INACTIVE.");
    }
}
