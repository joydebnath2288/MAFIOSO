package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.Course;

import java.math.BigDecimal;

/**
 * Response DTO for UK university courses.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CourseResponse {

    private Long id;
    private Long universityId;
    private String universityName;
    private String universityCity;
    private String courseName;
    private String degreeLevel;
    private String subjectArea;
    private String duration;
    private String intakeMonths;
    private BigDecimal tuitionFeeGbp;
    private String ieltsRequirement;
    private String academicRequirement;
    private String officialSourceUrl;
    private String status;
    private String lastVerifiedAt;
    private String createdAt;
    private String updatedAt;

    public static CourseResponse from(Course c) {
        if (c == null) {
            return null;
        }
        CourseResponse dto = new CourseResponse();
        dto.setId(c.getId());
        dto.setUniversityId(c.getUniversityId());
        dto.setUniversityName(c.getUniversityName());
        dto.setUniversityCity(c.getUniversityCity());
        dto.setCourseName(c.getCourseName());
        dto.setDegreeLevel(c.getDegreeLevel() != null ? c.getDegreeLevel().name().toUpperCase() : null);
        dto.setSubjectArea(c.getSubjectArea());
        dto.setDuration(c.getDuration());
        dto.setIntakeMonths(c.getIntakeMonths());
        dto.setTuitionFeeGbp(c.getTuitionFeeGbp());
        dto.setIeltsRequirement(c.getIeltsRequirement());
        dto.setAcademicRequirement(c.getAcademicRequirement());
        dto.setOfficialSourceUrl(c.getOfficialSourceUrl());
        dto.setStatus(c.getStatus() != null ? c.getStatus().name() : null);
        dto.setLastVerifiedAt(c.getLastVerifiedAt() != null ? c.getLastVerifiedAt().toString() : null);
        dto.setCreatedAt(c.getCreatedAt() != null ? c.getCreatedAt().toString() : null);
        dto.setUpdatedAt(c.getUpdatedAt() != null ? c.getUpdatedAt().toString() : null);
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

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getDegreeLevel() {
        return degreeLevel;
    }

    public void setDegreeLevel(String degreeLevel) {
        this.degreeLevel = degreeLevel;
    }

    public String getSubjectArea() {
        return subjectArea;
    }

    public void setSubjectArea(String subjectArea) {
        this.subjectArea = subjectArea;
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        this.duration = duration;
    }

    public String getIntakeMonths() {
        return intakeMonths;
    }

    public void setIntakeMonths(String intakeMonths) {
        this.intakeMonths = intakeMonths;
    }

    public BigDecimal getTuitionFeeGbp() {
        return tuitionFeeGbp;
    }

    public void setTuitionFeeGbp(BigDecimal tuitionFeeGbp) {
        this.tuitionFeeGbp = tuitionFeeGbp;
    }

    public String getIeltsRequirement() {
        return ieltsRequirement;
    }

    public void setIeltsRequirement(String ieltsRequirement) {
        this.ieltsRequirement = ieltsRequirement;
    }

    public String getAcademicRequirement() {
        return academicRequirement;
    }

    public void setAcademicRequirement(String academicRequirement) {
        this.academicRequirement = academicRequirement;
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
