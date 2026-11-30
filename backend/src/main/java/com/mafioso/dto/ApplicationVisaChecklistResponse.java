package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Aggregated visa checklist summary and items for a student study application.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApplicationVisaChecklistResponse {

    private Long applicationId;
    private String referenceNumber;
    private int totalItems;
    private int applicableCount;
    private int pendingCount;
    private int inProgressCount;
    private int submittedCount;
    private int verifiedCount;
    private int notApplicableCount;
    private int progressPercent;
    private int verifiedPercent;
    private String guidanceDisclaimer;
    private List<ApplicationVisaChecklistItemResponse> items;

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getReferenceNumber() {
        return referenceNumber;
    }

    public void setReferenceNumber(String referenceNumber) {
        this.referenceNumber = referenceNumber;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(int totalItems) {
        this.totalItems = totalItems;
    }

    public int getApplicableCount() {
        return applicableCount;
    }

    public void setApplicableCount(int applicableCount) {
        this.applicableCount = applicableCount;
    }

    public int getPendingCount() {
        return pendingCount;
    }

    public void setPendingCount(int pendingCount) {
        this.pendingCount = pendingCount;
    }

    public int getInProgressCount() {
        return inProgressCount;
    }

    public void setInProgressCount(int inProgressCount) {
        this.inProgressCount = inProgressCount;
    }

    public int getSubmittedCount() {
        return submittedCount;
    }

    public void setSubmittedCount(int submittedCount) {
        this.submittedCount = submittedCount;
    }

    public int getVerifiedCount() {
        return verifiedCount;
    }

    public void setVerifiedCount(int verifiedCount) {
        this.verifiedCount = verifiedCount;
    }

    public int getNotApplicableCount() {
        return notApplicableCount;
    }

    public void setNotApplicableCount(int notApplicableCount) {
        this.notApplicableCount = notApplicableCount;
    }

    public int getProgressPercent() {
        return progressPercent;
    }

    public void setProgressPercent(int progressPercent) {
        this.progressPercent = progressPercent;
    }

    public int getVerifiedPercent() {
        return verifiedPercent;
    }

    public void setVerifiedPercent(int verifiedPercent) {
        this.verifiedPercent = verifiedPercent;
    }

    public String getGuidanceDisclaimer() {
        return guidanceDisclaimer;
    }

    public void setGuidanceDisclaimer(String guidanceDisclaimer) {
        this.guidanceDisclaimer = guidanceDisclaimer;
    }

    public List<ApplicationVisaChecklistItemResponse> getItems() {
        return items;
    }

    public void setItems(List<ApplicationVisaChecklistItemResponse> items) {
        this.items = items;
    }
}
