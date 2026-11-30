package com.mafioso.dto;

/**
 * Request payload for admin management of UK Student Visa checklist templates.
 */
public class VisaChecklistTemplateRequest {

    private String itemKey;
    private String itemTitle;
    private String category;
    private String description;
    private String officialGuidanceUrl;
    private Boolean required;
    private Integer displayOrder;
    private String status;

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

    public Boolean getRequired() {
        return required;
    }

    public void setRequired(Boolean required) {
        this.required = required;
    }

    public Integer getDisplayOrder() {
        return displayOrder;
    }

    public void setDisplayOrder(Integer displayOrder) {
        this.displayOrder = displayOrder;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
