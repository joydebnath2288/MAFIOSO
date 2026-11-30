package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.AccommodationGuide;

/**
 * Response DTO for UK accommodation guidance entries.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccommodationGuideResponse {

    private Long id;
    private String title;
    private String cityOrRegion;
    private String accommodationType;
    private String summary;
    private String guidanceContent;
    private String estimatedWeeklyCostGbp;
    private String officialSourceUrl;
    private String status;
    private String lastVerifiedAt;
    private String createdAt;
    private String updatedAt;

    public static AccommodationGuideResponse from(AccommodationGuide g) {
        if (g == null) {
            return null;
        }
        AccommodationGuideResponse dto = new AccommodationGuideResponse();
        dto.setId(g.getId());
        dto.setTitle(g.getTitle());
        dto.setCityOrRegion(g.getCityOrRegion());
        dto.setAccommodationType(g.getAccommodationType() != null ? g.getAccommodationType().name() : null);
        dto.setSummary(g.getSummary());
        dto.setGuidanceContent(g.getGuidanceContent());
        dto.setEstimatedWeeklyCostGbp(g.getEstimatedWeeklyCostGbp());
        dto.setOfficialSourceUrl(g.getOfficialSourceUrl());
        dto.setStatus(g.getStatus() != null ? g.getStatus().name() : null);
        dto.setLastVerifiedAt(g.getLastVerifiedAt() != null ? g.getLastVerifiedAt().toString() : null);
        dto.setCreatedAt(g.getCreatedAt() != null ? g.getCreatedAt().toString() : null);
        dto.setUpdatedAt(g.getUpdatedAt() != null ? g.getUpdatedAt().toString() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getCityOrRegion() {
        return cityOrRegion;
    }

    public void setCityOrRegion(String cityOrRegion) {
        this.cityOrRegion = cityOrRegion;
    }

    public String getAccommodationType() {
        return accommodationType;
    }

    public void setAccommodationType(String accommodationType) {
        this.accommodationType = accommodationType;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public String getGuidanceContent() {
        return guidanceContent;
    }

    public void setGuidanceContent(String guidanceContent) {
        this.guidanceContent = guidanceContent;
    }

    public String getEstimatedWeeklyCostGbp() {
        return estimatedWeeklyCostGbp;
    }

    public void setEstimatedWeeklyCostGbp(String estimatedWeeklyCostGbp) {
        this.estimatedWeeklyCostGbp = estimatedWeeklyCostGbp;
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
