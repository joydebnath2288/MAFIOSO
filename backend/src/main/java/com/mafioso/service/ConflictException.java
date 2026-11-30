package com.mafioso.service;

/**
 * Thrown when an operation conflicts with existing state or unique constraints (HTTP 409).
 */
public class ConflictException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConflictException(String message) {
        super(message);
    }
}
