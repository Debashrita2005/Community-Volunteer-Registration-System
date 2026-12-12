package com.community.volunteer.entity;

/**
 * Application user roles for role-based access control.
 */
public enum Role {
    VOLUNTEER("Volunteer"),
    ADMIN("Administrator"),
    COORDINATOR("Coordinator");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
