package com.mafioso.model;

import java.time.Instant;

/**
 * Domain entity representing a UK university entry in {@code universities}.
 */
public class University {

    private Long id;
    private String name;
    private String city;
    private String region;
    private String country;
    private String officialSourceUrl;
    private String overview;
    private String entryRequirementsSummary;
    private String tuitionRangeGbp;
    private PublishStatus status;
    private Instant lastVerifiedAt;
    private Instant createdAt;
    private Instant updatedAt;
    private long activeCourseCount;
    private long totalCourseCount;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public long getActiveCourseCount() {
        return activeCourseCount;
    }

    public void setActiveCourseCount(long activeCourseCount) {
        this.activeCourseCount = activeCourseCount;
    }

    public long getTotalCourseCount() {
        return totalCourseCount;
    }

    public void setTotalCourseCount(long totalCourseCount) {
        this.totalCourseCount = totalCourseCount;
    }
}
