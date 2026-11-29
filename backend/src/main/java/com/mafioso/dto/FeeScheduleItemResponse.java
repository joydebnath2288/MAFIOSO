package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.math.BigDecimal;

/**
 * Server-computed consultancy fee option and current payment state for an application.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class FeeScheduleItemResponse {

    private Long applicationId;
    private String applicationReference;
    private String degreeLevel;
    private String preferredSubject;
    private String preferredUniversity;
    private String applicationStatus;
    private String feeType;
    private String feeLabel;
    private String description;
    private BigDecimal amount;
    private String currency;
    private boolean eligible;
    private String eligibilityStatus;
    private Long existingPaymentId;
    private String existingTransactionId;
    private String existingPaymentStatus;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getApplicationReference() {
        return applicationReference;
    }

    public void setApplicationReference(String applicationReference) {
        this.applicationReference = applicationReference;
    }

    public String getDegreeLevel() {
        return degreeLevel;
    }

    public void setDegreeLevel(String degreeLevel) {
        this.degreeLevel = degreeLevel;
    }

    public String getPreferredSubject() {
        return preferredSubject;
    }

    public void setPreferredSubject(String preferredSubject) {
        this.preferredSubject = preferredSubject;
    }

    public String getPreferredUniversity() {
        return preferredUniversity;
    }

    public void setPreferredUniversity(String preferredUniversity) {
        this.preferredUniversity = preferredUniversity;
    }

    public String getApplicationStatus() {
        return applicationStatus;
    }

    public void setApplicationStatus(String applicationStatus) {
        this.applicationStatus = applicationStatus;
    }

    public String getFeeType() {
        return feeType;
    }

    public void setFeeType(String feeType) {
        this.feeType = feeType;
    }

    public String getFeeLabel() {
        return feeLabel;
    }

    public void setFeeLabel(String feeLabel) {
        this.feeLabel = feeLabel;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public String getEligibilityStatus() {
        return eligibilityStatus;
    }

    public void setEligibilityStatus(String eligibilityStatus) {
        this.eligibilityStatus = eligibilityStatus;
    }

    public Long getExistingPaymentId() {
        return existingPaymentId;
    }

    public void setExistingPaymentId(Long existingPaymentId) {
        this.existingPaymentId = existingPaymentId;
    }

    public String getExistingTransactionId() {
        return existingTransactionId;
    }

    public void setExistingTransactionId(String existingTransactionId) {
        this.existingTransactionId = existingTransactionId;
    }

    public String getExistingPaymentStatus() {
        return existingPaymentStatus;
    }

    public void setExistingPaymentStatus(String existingPaymentStatus) {
        this.existingPaymentStatus = existingPaymentStatus;
    }
}
