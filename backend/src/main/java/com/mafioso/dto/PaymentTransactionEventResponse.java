package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.PaymentTransactionEvent;

import java.math.BigDecimal;

/**
 * Audit event representation for a payment transaction lifecycle entry.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentTransactionEventResponse {

    private Long id;
    private String eventType;
    private String eventSource;
    private String gatewayStatus;
    private String valId;
    private String bankTranId;
    private BigDecimal reportedAmount;
    private String reportedCurrency;
    private String validationResult;
    private boolean duplicate;
    private String note;
    private String createdAt;

    public static PaymentTransactionEventResponse from(PaymentTransactionEvent ev) {
        if (ev == null) {
            return null;
        }
        PaymentTransactionEventResponse dto = new PaymentTransactionEventResponse();
        dto.setId(ev.getId());
        dto.setEventType(ev.getEventType());
        dto.setEventSource(ev.getEventSource());
        dto.setGatewayStatus(ev.getGatewayStatus());
        dto.setValId(ev.getValId());
        dto.setBankTranId(ev.getBankTranId());
        dto.setReportedAmount(ev.getReportedAmount());
        dto.setReportedCurrency(ev.getReportedCurrency());
        dto.setValidationResult(ev.getValidationResult());
        dto.setDuplicate(ev.isDuplicate());
        dto.setNote(ev.getNote());
        dto.setCreatedAt(ev.getCreatedAt() != null ? ev.getCreatedAt().toString() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public String getEventSource() {
        return eventSource;
    }

    public void setEventSource(String eventSource) {
        this.eventSource = eventSource;
    }

    public String getGatewayStatus() {
        return gatewayStatus;
    }

    public void setGatewayStatus(String gatewayStatus) {
        this.gatewayStatus = gatewayStatus;
    }

    public String getValId() {
        return valId;
    }

    public void setValId(String valId) {
        this.valId = valId;
    }

    public String getBankTranId() {
        return bankTranId;
    }

    public void setBankTranId(String bankTranId) {
        this.bankTranId = bankTranId;
    }

    public BigDecimal getReportedAmount() {
        return reportedAmount;
    }

    public void setReportedAmount(BigDecimal reportedAmount) {
        this.reportedAmount = reportedAmount;
    }

    public String getReportedCurrency() {
        return reportedCurrency;
    }

    public void setReportedCurrency(String reportedCurrency) {
        this.reportedCurrency = reportedCurrency;
    }

    public String getValidationResult() {
        return validationResult;
    }

    public void setValidationResult(String validationResult) {
        this.validationResult = validationResult;
    }

    public boolean isDuplicate() {
        return duplicate;
    }

    public void setDuplicate(boolean duplicate) {
        this.duplicate = duplicate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }
}
