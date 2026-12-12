package com.community.volunteer.exception;

/**
 * Thrown when attempting to create a duplicate unique resource (e.g. email or registration).
 */
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) {
        super(message);
    }
}
