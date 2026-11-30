package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.Consultation;

/**
 * Response DTO for scheduled student consultation sessions.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConsultationResponse {

    private Long id;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private String studentPhoneNumber;
    private Long consultantId;
    private String consultantName;
    private String consultantEmail;
    private Long applicationId;
    private String applicationReference;
    private String topic;
    private String preferredDate;
    private String preferredTimeSlot;
    private String mode;
    private String status;
    private String studentNotes;
    private String consultantNotes;
    private String meetingLink;
    private String locationDetails;
    private String createdAt;
    private String updatedAt;

    public static ConsultationResponse from(Consultation c) {
        if (c == null) {
            return null;
        }
        ConsultationResponse dto = new ConsultationResponse();
        dto.setId(c.getId());
        dto.setStudentId(c.getStudentId());
        dto.setStudentName(c.getStudentName());
        dto.setStudentEmail(c.getStudentEmail());
        dto.setStudentPhoneNumber(c.getStudentPhoneNumber());
        dto.setConsultantId(c.getConsultantId());
        dto.setConsultantName(c.getConsultantName());
        dto.setConsultantEmail(c.getConsultantEmail());
        dto.setApplicationId(c.getApplicationId());
        dto.setApplicationReference(c.getApplicationReference());
        dto.setTopic(c.getTopic());
        dto.setPreferredDate(c.getPreferredDate() != null ? c.getPreferredDate().toString() : null);
        dto.setPreferredTimeSlot(c.getPreferredTimeSlot());
        dto.setMode(c.getMode() != null ? c.getMode().name() : null);
        dto.setStatus(c.getStatus() != null ? c.getStatus().name() : null);
        dto.setStudentNotes(c.getStudentNotes());
        dto.setConsultantNotes(c.getConsultantNotes());
        dto.setMeetingLink(c.getMeetingLink());
        dto.setLocationDetails(c.getLocationDetails());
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

    public Long getStudentId() {
        return studentId;
    }

    public void setStudentId(Long studentId) {
        this.studentId = studentId;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public void setStudentEmail(String studentEmail) {
        this.studentEmail = studentEmail;
    }

    public String getStudentPhoneNumber() {
        return studentPhoneNumber;
    }

    public void setStudentPhoneNumber(String studentPhoneNumber) {
        this.studentPhoneNumber = studentPhoneNumber;
    }

    public Long getConsultantId() {
        return consultantId;
    }

    public void setConsultantId(Long consultantId) {
        this.consultantId = consultantId;
    }

    public String getConsultantName() {
        return consultantName;
    }

    public void setConsultantName(String consultantName) {
        this.consultantName = consultantName;
    }

    public String getConsultantEmail() {
        return consultantEmail;
    }

    public void setConsultantEmail(String consultantEmail) {
        this.consultantEmail = consultantEmail;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public String getApplicationReference() {
        return applicationReference;
    }

    public void setApplicationReference(String applicationReference) {
        this.applicationReference = applicationReference;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public String getPreferredDate() {
        return preferredDate;
    }

    public void setPreferredDate(String preferredDate) {
        this.preferredDate = preferredDate;
    }

    public String getPreferredTimeSlot() {
        return preferredTimeSlot;
    }

    public void setPreferredTimeSlot(String preferredTimeSlot) {
        this.preferredTimeSlot = preferredTimeSlot;
    }

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getStudentNotes() {
        return studentNotes;
    }

    public void setStudentNotes(String studentNotes) {
        this.studentNotes = studentNotes;
    }

    public String getConsultantNotes() {
        return consultantNotes;
    }

    public void setConsultantNotes(String consultantNotes) {
        this.consultantNotes = consultantNotes;
    }

    public String getMeetingLink() {
        return meetingLink;
    }

    public void setMeetingLink(String meetingLink) {
        this.meetingLink = meetingLink;
    }

    public String getLocationDetails() {
        return locationDetails;
    }

    public void setLocationDetails(String locationDetails) {
        this.locationDetails = locationDetails;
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
