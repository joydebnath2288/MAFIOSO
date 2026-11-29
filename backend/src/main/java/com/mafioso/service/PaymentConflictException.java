package com.mafioso.service;

/**
 * Thrown when a duplicate payment initiation conflicts with an existing
 * pending or verified successful payment for the same application and fee.
 */
public class PaymentConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PaymentConflictException(String message) {
        super(message);
    }
}
