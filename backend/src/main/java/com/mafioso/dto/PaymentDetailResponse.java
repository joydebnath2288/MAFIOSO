package com.mafioso.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Detailed payment view including transaction audit events.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PaymentDetailResponse {

    private PaymentResponse payment;
    private List<PaymentTransactionEventResponse> events;

    public PaymentResponse getPayment() {
        return payment;
    }

    public void setPayment(PaymentResponse payment) {
        this.payment = payment;
    }

    public List<PaymentTransactionEventResponse> getEvents() {
        return events;
    }

    public void setEvents(List<PaymentTransactionEventResponse> events) {
        this.events = events;
    }
}
