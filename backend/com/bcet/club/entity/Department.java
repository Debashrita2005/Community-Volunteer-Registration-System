package com.bcet.club.entity;

/**
 * Academic departments at BCET, Durgapur.
 */
public enum Department {
    CSE("Computer Science & Engineering (CSE)"),
    CSE_AIML("Computer Science Engineering (AI & ML)"),
    IT("Information Technology (IT)"),
    ECE("Electronics & Communication (ECE)"),
    EE("Electrical Engineering (EE)"),
    ME("Mechanical Engineering (ME)"),
    CE("Civil Engineering (CE)"),
    MCA("Master of Computer Applications (MCA)"),
    MBA("Master of Business Administration (MBA)"),
    OTHER("Other");

    private final String displayName;

    Department(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
