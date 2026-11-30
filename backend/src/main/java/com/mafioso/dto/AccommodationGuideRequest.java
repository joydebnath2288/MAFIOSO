package com.mafioso.dto;

/**
 * Request payload for admin management of UK accommodation guidance entries.
 */
public class AccommodationGuideRequest {

    private String title;
    private String cityOrRegion;
    private String accommodationType;
    private String summary;
    private String guidanceContent;
    private String estimatedWeeklyCostGbp;
    private String officialSourceUrl;
    private String status;
    private String lastVerifiedAt;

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
}
