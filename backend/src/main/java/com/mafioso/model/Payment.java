package com.mafioso.model;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Domain entity representing a payment record in {@code payments}.
 */
public class Payment {

    private Long id;
    private String paymentUid;
    private String transactionId;
    private Long studentId;
    private Long applicationId;
    private ConsultancyFeeType feeType;
    private String feeLabel;
    private BigDecimal amount;
    private String currency;
    private PaymentStatus paymentStatus;
    private String gateway;
    private String gatewaySessionKey;
    private String gatewayUrl;
    private String gatewayTransactionId;
    private String bankTranId;
    private PaymentValidationStatus validationStatus;
    private String paymentMethod;
    private String cardBrand;
    private String cardIssuer;
    private BigDecimal storeAmount;
    private String receiptNumber;
    private String failureReason;
    private Instant validatedAt;
    private Instant paidAt;
    private Instant createdAt;
    private Instant updatedAt;

    // Joined display fields
    private String studentName;
    private String studentEmail;
    private String studentPhoneNumber;
    private String applicationReference;
    private String applicationDegreeLevel;
    private String applicationSubject;
    private String applicationUniversity;
    private String applicationIntake;
    private Long assignedConsultantId;
    private String assignedConsultantName;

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

    public Long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(Long applicationId) {
        this.applicationId = applicationId;
    }

    public ConsultancyFeeType getFeeType() {
        return feeType;
    }

    public void setFeeType(ConsultancyFeeType feeType) {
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

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public void setPaymentStatus(PaymentStatus paymentStatus) {
        this.paymentStatus = paymentStatus;
    }

    public String getGateway() {
        return gateway;
    }

    public void setGateway(String gateway) {
        this.gateway = gateway;
    }

    public String getGatewaySessionKey() {
        return gatewaySessionKey;
    }

    public void setGatewaySessionKey(String gatewaySessionKey) {
        this.gatewaySessionKey = gatewaySessionKey;
    }

    public String getGatewayUrl() {
        return gatewayUrl;
    }

    public void setGatewayUrl(String gatewayUrl) {
        this.gatewayUrl = gatewayUrl;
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

    public PaymentValidationStatus getValidationStatus() {
        return validationStatus;
    }

    public void setValidationStatus(PaymentValidationStatus validationStatus) {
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

    public BigDecimal getStoreAmount() {
        return storeAmount;
    }

    public void setStoreAmount(BigDecimal storeAmount) {
        this.storeAmount = storeAmount;
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public void setReceiptNumber(String receiptNumber) {
        this.receiptNumber = receiptNumber;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public void setFailureReason(String failureReason) {
        this.failureReason = failureReason;
    }

    public Instant getValidatedAt() {
        return validatedAt;
    }

    public void setValidatedAt(Instant validatedAt) {
        this.validatedAt = validatedAt;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(Instant paidAt) {
        this.paidAt = paidAt;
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
}
