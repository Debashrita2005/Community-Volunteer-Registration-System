package com.bcet.club.entity;

/**
 * Position held by a user inside a BCET club.
 */
public enum ClubPosition {
    MEMBER("Member"),
    CLUB_HEAD("Club Head");

    private final String displayName;

    ClubPosition(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
