package com.mafioso.dto;

/**
 * Student payment initiation request payload.
 * Monetary amount, currency, and student identity are intentionally excluded and
 * resolved exclusively on the backend.
 */
public class InitiatePaymentRequest {

    private Long applicationId;
    private String feeType;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getFeeType() {
        return feeType;
    }

    public void setFeeType(String feeType) {
        this.feeType = feeType;
    }
}
