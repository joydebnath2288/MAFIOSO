package com.mafioso.model;

import java.util.Locale;

/**
 * Server-side SSLCOMMERZ Order Validation API verification states.
 */
public enum PaymentValidationStatus {
    UNVERIFIED,
    VALID,
    VALIDATED,
    FAILED,
    AMOUNT_MISMATCH,
    CURRENCY_MISMATCH,
    TRANSACTION_MISMATCH,
    INVALID;

    public static PaymentValidationStatus fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return UNVERIFIED;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (PaymentValidationStatus value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        return INVALID;
    }

    public boolean isVerifiedSuccess() {
        return this == VALID || this == VALIDATED;
    }
}
