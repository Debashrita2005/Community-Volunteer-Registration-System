package com.community.volunteer.entity;

/**
 * Notification types sent to users in-app (and optionally via email).
 */
public enum NotificationType {
    REGISTRATION_SUCCESS("Registration Submitted"),
    REGISTRATION_APPROVED("Registration Approved"),
    REGISTRATION_REJECTED("Registration Rejected"),
    EVENT_REMINDER("Event Reminder"),
    EVENT_CANCELLED("Event Cancelled"),
    CERTIFICATE_AVAILABLE("Certificate Available"),
    GENERAL("General");

    private final String displayName;

    NotificationType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
