package com.mafioso.model;

import java.util.Locale;

/**
 * Authoritative lifecycle states for a consultancy payment record.
 */
public enum PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    CANCELLED,
    INVALID;

    public static PaymentStatus fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Payment status is required.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (PaymentStatus value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unsupported payment status: " + raw);
    }

    public boolean isTerminalSuccess() {
        return this == SUCCESS;
    }

    public boolean blocksNewInitiation() {
        return this == PENDING || this == SUCCESS;
    }
}
