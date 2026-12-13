package com.bcet.club.entity;

/**
 * In-app and email notification types.
 */
public enum NotificationType {
    REGISTRATION_RECEIVED("Registration Received"),
    REGISTRATION_APPROVED("Registration Approved"),
    REGISTRATION_REJECTED("Registration Rejected"),
    EVENT_REMINDER("Event Reminder"),
    EVENT_CANCELLED("Event Cancelled"),
    EVENT_RESCHEDULED("Event Rescheduled"),
    CERTIFICATE_READY("Certificate Ready"),
    GENERAL("General");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
