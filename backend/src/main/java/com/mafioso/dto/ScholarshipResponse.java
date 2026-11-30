package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.Scholarship;

/**
 * Response DTO for UK scholarship records.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ScholarshipResponse {

    private Long id;
    private Long universityId;
    private String universityName;
    private String universityCity;
    private String title;
    private String provider;
    private String degreeLevel;
    private String fundingType;
    private String amountSummary;
    private String eligibilitySummary;
    private String applicationDeadline;
    private String officialSourceUrl;
    private String status;
    private String lastVerifiedAt;
    private String createdAt;
    private String updatedAt;

    public static ScholarshipResponse from(Scholarship s) {
        if (s == null) {
            return null;
        }
        ScholarshipResponse dto = new ScholarshipResponse();
        dto.setId(s.getId());
        dto.setUniversityId(s.getUniversityId());
        dto.setUniversityName(s.getUniversityName());
        dto.setUniversityCity(s.getUniversityCity());
        dto.setTitle(s.getTitle());
        dto.setProvider(s.getProvider());
        dto.setDegreeLevel(s.getDegreeLevel() != null ? s.getDegreeLevel().name() : null);
        dto.setFundingType(s.getFundingType());
        dto.setAmountSummary(s.getAmountSummary());
        dto.setEligibilitySummary(s.getEligibilitySummary());
        dto.setApplicationDeadline(s.getApplicationDeadline() != null ? s.getApplicationDeadline().toString() : null);
        dto.setOfficialSourceUrl(s.getOfficialSourceUrl());
        dto.setStatus(s.getStatus() != null ? s.getStatus().name() : null);
        dto.setLastVerifiedAt(s.getLastVerifiedAt() != null ? s.getLastVerifiedAt().toString() : null);
        dto.setCreatedAt(s.getCreatedAt() != null ? s.getCreatedAt().toString() : null);
        dto.setUpdatedAt(s.getUpdatedAt() != null ? s.getUpdatedAt().toString() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUniversityId() {
        return universityId;
    }

    public void setUniversityId(Long universityId) {
        this.universityId = universityId;
    }

    public String getUniversityName() {
        return universityName;
    }

    public void setUniversityName(String universityName) {
        this.universityName = universityName;
    }

    public String getUniversityCity() {
        return universityCity;
    }

    public void setUniversityCity(String universityCity) {
        this.universityCity = universityCity;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getDegreeLevel() {
        return degreeLevel;
    }

    public void setDegreeLevel(String degreeLevel) {
        this.degreeLevel = degreeLevel;
    }

    public String getFundingType() {
        return fundingType;
    }

    public void setFundingType(String fundingType) {
        this.fundingType = fundingType;
    }

    public String getAmountSummary() {
        return amountSummary;
    }

    public void setAmountSummary(String amountSummary) {
        this.amountSummary = amountSummary;
    }

    public String getEligibilitySummary() {
        return eligibilitySummary;
    }

    public void setEligibilitySummary(String eligibilitySummary) {
        this.eligibilitySummary = eligibilitySummary;
    }

    public String getApplicationDeadline() {
        return applicationDeadline;
    }

    public void setApplicationDeadline(String applicationDeadline) {
        this.applicationDeadline = applicationDeadline;
    }

    public String getOfficialSourceUrl() {
        return officialSourceUrl;
    }

    public void setOfficialSourceUrl(String officialSourceUrl) {
        this.officialSourceUrl = officialSourceUrl;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getLastVerifiedAt() {
        return lastVerifiedAt;
    }

    public void setLastVerifiedAt(String lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
