package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.VisaChecklistTemplate;

/**
 * Response DTO for reusable UK Student Visa checklist templates.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class VisaChecklistTemplateResponse {

    private Long id;
    private String itemKey;
    private String itemTitle;
    private String category;
    private String description;
    private String officialGuidanceUrl;
    private boolean required;
    private int displayOrder;
    private String status;
    private String createdAt;
    private String updatedAt;

    public static VisaChecklistTemplateResponse from(VisaChecklistTemplate tpl) {
        if (tpl == null) {
            return null;
        }
        VisaChecklistTemplateResponse dto = new VisaChecklistTemplateResponse();
        dto.setId(tpl.getId());
        dto.setItemKey(tpl.getItemKey());
        dto.setItemTitle(tpl.getItemTitle());
        dto.setCategory(tpl.getCategory());
        dto.setDescription(tpl.getDescription());
        dto.setOfficialGuidanceUrl(tpl.getOfficialGuidanceUrl());
        dto.setRequired(tpl.isRequired());
        dto.setDisplayOrder(tpl.getDisplayOrder());
        dto.setStatus(tpl.getStatus() != null ? tpl.getStatus().name() : null);
        dto.setCreatedAt(tpl.getCreatedAt() != null ? tpl.getCreatedAt().toString() : null);
        dto.setUpdatedAt(tpl.getUpdatedAt() != null ? tpl.getUpdatedAt().toString() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getItemKey() {
        return itemKey;
    }

    public void setItemKey(String itemKey) {
        this.itemKey = itemKey;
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
