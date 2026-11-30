package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.ApplicationVisaChecklistItem;

/**
 * Response DTO for an individual application-linked visa checklist item.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApplicationVisaChecklistItemResponse {

    private Long id;
    private Long applicationId;
    private Long templateId;
    private String itemTitle;
    private String category;
    private String description;
    private String officialGuidanceUrl;
    private boolean required;
    private int displayOrder;
    private String status;
    private String studentNotes;
    private String consultantNotes;
    private String updatedByName;
    private String verifiedByName;
    private String verifiedAt;
    private String updatedAt;

    public static ApplicationVisaChecklistItemResponse from(ApplicationVisaChecklistItem item) {
        if (item == null) {
            return null;
        }
        ApplicationVisaChecklistItemResponse dto = new ApplicationVisaChecklistItemResponse();
        dto.setId(item.getId());
        dto.setApplicationId(item.getApplicationId());
        dto.setTemplateId(item.getTemplateId());
        dto.setItemTitle(item.getItemTitle());
        dto.setCategory(item.getCategory());
        dto.setDescription(item.getDescription());
        dto.setOfficialGuidanceUrl(item.getOfficialGuidanceUrl());
        dto.setRequired(item.isRequired());
        dto.setDisplayOrder(item.getDisplayOrder());
        dto.setStatus(item.getStatus() != null ? item.getStatus().name() : null);
        dto.setStudentNotes(item.getStudentNotes());
        dto.setConsultantNotes(item.getConsultantNotes());
        dto.setUpdatedByName(item.getUpdatedByName());
        dto.setVerifiedByName(item.getVerifiedByName());
        dto.setVerifiedAt(item.getVerifiedAt() != null ? item.getVerifiedAt().toString() : null);
        dto.setUpdatedAt(item.getUpdatedAt() != null ? item.getUpdatedAt().toString() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getTemplateId() {
        return templateId;
    }

    public void setTemplateId(Long templateId) {
        this.templateId = templateId;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public void setItemTitle(String itemTitle) {
        this.itemTitle = itemTitle;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getOfficialGuidanceUrl() {
        return officialGuidanceUrl;
    }

    public void setOfficialGuidanceUrl(String officialGuidanceUrl) {
        this.officialGuidanceUrl = officialGuidanceUrl;
    }

    public boolean isRequired() {
        return required;
    }

    public void setRequired(boolean required) {
        this.required = required;
    }

    public int getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(int displayOrder) {
        this.displayOrder = displayOrder;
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

    public String getUpdatedByName() {
        return updatedByName;
    }

    public void setUpdatedByName(String updatedByName) {
        this.updatedByName = updatedByName;
    }

    public String getVerifiedByName() {
        return verifiedByName;
    }

    public void setVerifiedByName(String verifiedByName) {
        this.verifiedByName = verifiedByName;
    }

    public String getVerifiedAt() {
        return verifiedAt;
    }

    public void setVerifiedAt(String verifiedAt) {
        this.verifiedAt = verifiedAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
