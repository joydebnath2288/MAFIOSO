package com.mafioso.model;

import java.util.Locale;

/**
 * Supported consultancy fee categories whose monetary amounts are determined exclusively on the server.
 */
public enum ConsultancyFeeType {
    APPLICATION_PROCESSING("Application Processing Fee", "Initial university application review & submission handling"),
    CONSULTANCY_FEE("UK Admissions Consultancy Fee", "End-to-end UK admissions advisory, SOP review & university placement"),
    VISA_GUIDANCE("Student Visa Guidance Fee", "CAS & UK Student Route visa preparation and financial compliance review");

    private final String label;
    private final String description;

    ConsultancyFeeType(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public static ConsultancyFeeType fromString(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new IllegalArgumentException("Fee type is required.");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        for (ConsultancyFeeType value : values()) {
            if (value.name().equals(normalized)) {
                return value;
            }
        }
        throw new IllegalArgumentException("Unsupported consultancy fee type: " + raw);
    }
}
