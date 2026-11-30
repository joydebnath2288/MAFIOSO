package com.mafioso.model;

import java.time.Instant;

/**
 * Admin-managed UK accommodation guidance entry in {@code accommodation_guides}.
 */
public class AccommodationGuide {

    private Long id;
    private String title;
    private String cityOrRegion;
    private AccommodationType accommodationType;
    private String summary;
    private String guidanceContent;
    private String estimatedWeeklyCostGbp;
    private String officialSourceUrl;
    private PublishStatus status;
    private Instant lastVerifiedAt;
    private Instant createdAt;
    private Instant updatedAt;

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

    public AccommodationType getAccommodationType() {
        return accommodationType;
    }

    public void setAccommodationType(AccommodationType accommodationType) {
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

    public PublishStatus getStatus() {
        return status;
    }

    public void setStatus(PublishStatus status) {
        this.status = status;
    }

    public Instant getLastVerifiedAt() {
        return lastVerifiedAt;
    }

    public void setLastVerifiedAt(Instant lastVerifiedAt) {
        this.lastVerifiedAt = lastVerifiedAt;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
