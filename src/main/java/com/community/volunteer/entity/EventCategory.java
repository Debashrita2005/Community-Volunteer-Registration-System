package com.community.volunteer.entity;

/**
 * Categories for community volunteer events.
 */
public enum EventCategory {
    TREE_PLANTATION("Tree Plantation"),
    BLOOD_DONATION("Blood Donation"),
    CLEANLINESS("Cleanliness Drive"),
    FOOD_DISTRIBUTION("Food Distribution"),
    OTHER("Other");

    private final String displayName;

    EventCategory(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
