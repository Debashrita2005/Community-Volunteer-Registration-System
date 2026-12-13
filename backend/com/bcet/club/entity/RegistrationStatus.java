package com.bcet.club.entity;

/**
 * Approval/lifecycle status of a student's event registration.
 */
public enum RegistrationStatus {
    PENDING("Pending"),
    APPLIED("Applied"),
    APPROVED("Approved"),
    REJECTED("Rejected"),
    WITHDRAWN("Withdrawn"),
    ATTENDED("Attended"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String displayName;

    RegistrationStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
