package com.community.volunteer.exception;

/**
 * Thrown when a domain or business rule validation fails.
 */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
