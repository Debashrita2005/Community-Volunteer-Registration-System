package com.bcet.club.entity;

/**
 * Categories for club-organized events at BCET.
 */
public enum EventCategory {
    BLOOD_DONATION("Blood Donation"),
    TREE_PLANTATION("Tree Plantation"),
    CLEANLINESS_DRIVE("Cleanliness Drive"),
    EDUCATIONAL_CAMPAIGN("Educational Campaign"),
    WORKSHOP("Workshop"),
    HACKATHON("Hackathon"),
    SEMINAR("Seminar"),
    COMPETITION("Competition"),
    SOCIAL_SERVICE("Social Service"),
    CULTURAL("Cultural"),
    OTHER("Other");

    private final String displayName;

    EventCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
