package com.bcet.club.entity;

/**
 * Platform authorization roles for BCET Club & Event Management System.
 */
public enum Role {
    SUPER_ADMIN("Super Admin"),
    CLUB_HEAD("Club Head"),
    STUDENT("Student");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
