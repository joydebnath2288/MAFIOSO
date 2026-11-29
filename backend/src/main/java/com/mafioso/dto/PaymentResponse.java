package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.mafioso.model.Payment;
import com.mafioso.model.PaymentStatus;

import java.math.BigDecimal;

/**
 * Safe payment record DTO returned to authorized students and staff.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentResponse {

    private Long id;
    private String paymentUid;
    private String transactionId;
    private Long studentId;
    private String studentName;
    private String studentEmail;
    private Long applicationId;
    private String applicationReference;
    private String applicationDegreeLevel;
    private String applicationSubject;
    private String applicationUniversity;
    private String applicationIntake;
    private Long assignedConsultantId;
    private String assignedConsultantName;
    private String feeType;
    private String feeLabel;
    private BigDecimal amount;
    private String currency;
    private String paymentStatus;
    private String gateway;
    private String gatewayTransactionId;
    private String bankTranId;
    private String validationStatus;
    private String paymentMethod;
    private String cardBrand;
    private String cardIssuer;
    private String receiptNumber;
    private boolean receiptAvailable;
    private String failureReason;
    private String validatedAt;
    private String paidAt;
    private String createdAt;
    private String updatedAt;

    public static PaymentResponse from(Payment p) {
        if (p == null) {
            return null;
        }
        PaymentResponse dto = new PaymentResponse();
        dto.setId(p.getId());
        dto.setPaymentUid(p.getPaymentUid());
        dto.setTransactionId(p.getTransactionId());
        dto.setStudentId(p.getStudentId());
        dto.setStudentName(p.getStudentName());
        dto.setStudentEmail(p.getStudentEmail());
        dto.setApplicationId(p.getApplicationId());
        dto.setApplicationReference(p.getApplicationReference());
        dto.setApplicationDegreeLevel(p.getApplicationDegreeLevel());
        dto.setApplicationSubject(p.getApplicationSubject());
        dto.setApplicationUniversity(p.getApplicationUniversity());
        dto.setApplicationIntake(p.getApplicationIntake());
        dto.setAssignedConsultantId(p.getAssignedConsultantId());
        dto.setAssignedConsultantName(p.getAssignedConsultantName());
        dto.setFeeType(p.getFeeType() != null ? p.getFeeType().name() : null);
        dto.setFeeLabel(p.getFeeLabel());
        dto.setAmount(p.getAmount());
        dto.setCurrency(p.getCurrency());
        dto.setPaymentStatus(p.getPaymentStatus() != null ? p.getPaymentStatus().name() : null);
        dto.setGateway(p.getGateway());
        dto.setGatewayTransactionId(p.getGatewayTransactionId());
        dto.setBankTranId(p.getBankTranId());
        dto.setValidationStatus(p.getValidationStatus() != null ? p.getValidationStatus().name() : null);
        dto.setPaymentMethod(p.getPaymentMethod());
        dto.setCardBrand(p.getCardBrand());
        dto.setCardIssuer(p.getCardIssuer());
        dto.setReceiptNumber(p.getReceiptNumber());
        boolean verifiedSuccess = p.getPaymentStatus() == PaymentStatus.SUCCESS
                && p.getValidationStatus() != null
                && p.getValidationStatus().isVerifiedSuccess()
                && p.getReceiptNumber() != null;
        dto.setReceiptAvailable(verifiedSuccess);
        dto.setFailureReason(p.getFailureReason());
        dto.setValidatedAt(p.getValidatedAt() != null ? p.getValidatedAt().toString() : null);
        dto.setPaidAt(p.getPaidAt() != null ? p.getPaidAt().toString() : null);
        dto.setCreatedAt(p.getCreatedAt() != null ? p.getCreatedAt().toString() : null);
        dto.setUpdatedAt(p.getUpdatedAt() != null ? p.getUpdatedAt().toString() : null);
        return dto;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPaymentUid() {
        return paymentUid;
    }

    public void setPaymentUid(String paymentUid) {
        this.paymentUid = paymentUid;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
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

    public String getApplicationDegreeLevel() {
        return applicationDegreeLevel;
    }

    public void setApplicationDegreeLevel(String applicationDegreeLevel) {
        this.applicationDegreeLevel = applicationDegreeLevel;
    }

    public String getApplicationSubject() {
        return applicationSubject;
    }

    public void setApplicationSubject(String applicationSubject) {
        this.applicationSubject = applicationSubject;
    }

    public String getApplicationUniversity() {
        return applicationUniversity;
    }

    public void setApplicationUniversity(String applicationUniversity) {
        this.applicationUniversity = applicationUniversity;
    }

    public String getApplicationIntake() {
        return applicationIntake;
    }

    public void setApplicationIntake(String applicationIntake) {
        this.applicationIntake = applicationIntake;
    }

    public Long getAssignedConsultantId() {
        return assignedConsultantId;
    }

    public void setAssignedConsultantId(Long assignedConsultantId) {
        this.assignedConsultantId = assignedConsultantId;
    }

    public String getAssignedConsultantName() {
        return assignedConsultantName;
    }

    public void setAssignedConsultantName(String assignedConsultantName) {
        this.assignedConsultantName = assignedConsultantName;
    }

    public String getFeeType() {
        return feeType;
    }

    public void setFeeType(String feeType) {
        this.feeType = feeType;
    }

    public String getFeeLabel() {
        return feeLabel;
    }

    public void setFeeLabel(String feeLabel) {
        this.feeLabel = feeLabel;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public String getGatewayTransactionId() {
        return gatewayTransactionId;
    }

    public void setGatewayTransactionId(String gatewayTransactionId) {
        this.gatewayTransactionId = gatewayTransactionId;
    }

    public String getBankTranId() {
        return bankTranId;
    }

    public void setBankTranId(String bankTranId) {
        this.bankTranId = bankTranId;
    }

    public String getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(String validationStatus) {
        this.validationStatus = validationStatus;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getCardBrand() {
        return cardBrand;
    }

    public void setCardBrand(String cardBrand) {
        this.cardBrand = cardBrand;
    }

    public String getCardIssuer() {
        return cardIssuer;
    }

    public void setCardIssuer(String cardIssuer) {
        this.cardIssuer = cardIssuer;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public boolean isReceiptAvailable() {
        return receiptAvailable;
    }

    public void setReceiptAvailable(boolean receiptAvailable) {
        this.receiptAvailable = receiptAvailable;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public String getValidatedAt() {
        return validatedAt;
    }

    public void setValidatedAt(String validatedAt) {
        this.validatedAt = validatedAt;
    }

    public String getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(String paidAt) {
        this.paidAt = paidAt;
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
