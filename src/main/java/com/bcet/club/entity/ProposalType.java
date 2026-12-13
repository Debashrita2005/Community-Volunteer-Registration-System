package com.bcet.club.entity;

public enum ProposalType {
    EVENT_REQUEST("Event Request"),
    CLUB_FORMATION("Club Formation");

    private final String displayName;

    ProposalType(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
