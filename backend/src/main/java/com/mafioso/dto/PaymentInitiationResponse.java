package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Response returned when a student initiates a payment session with SSLCOMMERZ.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentInitiationResponse {

    private PaymentResponse payment;
    private String gatewayPageUrl;
    private boolean sandboxMode;

    public PaymentResponse getPayment() {
        return payment;
    }

    public void setPayment(PaymentResponse payment) {
        this.payment = payment;
    }

    public String getGatewayPageUrl() {
        return gatewayPageUrl;
    }

    public void setGatewayPageUrl(String gatewayPageUrl) {
        this.gatewayPageUrl = gatewayPageUrl;
    }

    public boolean isSandboxMode() {
        return sandboxMode;
    }

    public void setSandboxMode(boolean sandboxMode) {
        this.sandboxMode = sandboxMode;
    }
}
