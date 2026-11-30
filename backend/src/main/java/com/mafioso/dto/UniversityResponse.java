package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.University;

import java.util.List;

/**
 * Response DTO for UK university directory entries.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UniversityResponse {

    private Long id;
    private String name;
    private String city;
    private String region;
    private String country;
    private String officialSourceUrl;
    private String overview;
    private String entryRequirementsSummary;
    private String tuitionRangeGbp;
    private String status;
    private long activeCourseCount;
    private long totalCourseCount;
    private String lastVerifiedAt;
    private String createdAt;
    private String updatedAt;
    private List<CourseResponse> courses;

    public static UniversityResponse from(University u) {
        if (u == null) {
            return null;
        }
        UniversityResponse dto = new UniversityResponse();
        dto.setId(u.getId());
        dto.setName(u.getName());
        dto.setCity(u.getCity());
        dto.setRegion(u.getRegion());
        dto.setCountry(u.getCountry());
        dto.setOfficialSourceUrl(u.getOfficialSourceUrl());
        dto.setOverview(u.getOverview());
        dto.setEntryRequirementsSummary(u.getEntryRequirementsSummary());
        dto.setTuitionRangeGbp(u.getTuitionRangeGbp());
        dto.setStatus(u.getStatus() != null ? u.getStatus().name() : null);
        dto.setActiveCourseCount(u.getActiveCourseCount());
        dto.setTotalCourseCount(u.getTotalCourseCount());
        dto.setLastVerifiedAt(u.getLastVerifiedAt() != null ? u.getLastVerifiedAt().toString() : null);
        dto.setCreatedAt(u.getCreatedAt() != null ? u.getCreatedAt().toString() : null);
        dto.setUpdatedAt(u.getUpdatedAt() != null ? u.getUpdatedAt().toString() : null);
        return dto;
    }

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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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

    public List<CourseResponse> getCourses() {
        return courses;
    }

    public void setCourses(List<CourseResponse> courses) {
        this.courses = courses;
    }
}
