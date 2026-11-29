package com.mafioso.service;

/**
 * Thrown when the SSLCOMMERZ payment gateway is unconfigured, unreachable,
 * or rejects a session initialization request.
 */
public class PaymentGatewayException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public PaymentGatewayException(String message) {
        super(message);
    }
}
