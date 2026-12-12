package com.community.volunteer.exception;

/**
 * Thrown when an authenticated user attempts an action on a resource they do not own.
 */
public class UnauthorizedAccessException extends RuntimeException {
    public UnauthorizedAccessException(String message) {
        super(message);
    }
}
