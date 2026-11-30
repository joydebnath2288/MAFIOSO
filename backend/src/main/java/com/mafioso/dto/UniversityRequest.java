package com.mafioso.dto;

/**
 * Request payload for admin creation and updates of UK universities.
 */
public class UniversityRequest {

    private String name;
    private String city;
    private String region;
    private String country;
    private String officialSourceUrl;
    private String overview;
    private String entryRequirementsSummary;
    private String tuitionRangeGbp;
    private String status;
    private String lastVerifiedAt;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getOfficialSourceUrl() {
        return officialSourceUrl;
    }

    public void setOfficialSourceUrl(String officialSourceUrl) {
        this.officialSourceUrl = officialSourceUrl;
    }

    public String getOverview() {
        return overview;
    }

    public void setOverview(String overview) {
        this.overview = overview;
    }

    public String getEntryRequirementsSummary() {
        return entryRequirementsSummary;
    }

    public void setEntryRequirementsSummary(String entryRequirementsSummary) {
        this.entryRequirementsSummary = entryRequirementsSummary;
    }

    public String getTuitionRangeGbp() {
        return tuitionRangeGbp;
    }

    public void setTuitionRangeGbp(String tuitionRangeGbp) {
        this.tuitionRangeGbp = tuitionRangeGbp;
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
