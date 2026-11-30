package com.mafioso.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Domain entity representing a UK university course in {@code courses}.
 */
public class Course {

    private Long id;
    private Long universityId;
    private String universityName;
    private String universityCity;
    private String universityStatus;
    private String courseName;
    private DegreeLevel degreeLevel;
    private String subjectArea;
    private String duration;
    private String intakeMonths;
    private BigDecimal tuitionFeeGbp;
    private String ieltsRequirement;
    private String academicRequirement;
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

    public String getUniversityStatus() {
        return universityStatus;
    }

    public void setUniversityStatus(String universityStatus) {
        this.universityStatus = universityStatus;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public DegreeLevel getDegreeLevel() {
        return degreeLevel;
    }

    public void setDegreeLevel(DegreeLevel degreeLevel) {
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
