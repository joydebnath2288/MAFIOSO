package com.mafioso.dto;

/**
 * Request payload for admin creation and updates of university courses.
 */
public class CourseRequest {

    private Long universityId;
    private String courseName;
    private String degreeLevel;
    private String subjectArea;
    private String duration;
    private String intakeMonths;
    private String tuitionFeeGbp;
    private String ieltsRequirement;
    private String academicRequirement;
    private String officialSourceUrl;
    private String status;
    private String lastVerifiedAt;

    public Long getUniversityId() {
        return universityId;
    }

    public void setUniversityId(Long universityId) {
        this.universityId = universityId;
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

    public String getTuitionFeeGbp() {
        return tuitionFeeGbp;
    }

    public void setTuitionFeeGbp(String tuitionFeeGbp) {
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
}
