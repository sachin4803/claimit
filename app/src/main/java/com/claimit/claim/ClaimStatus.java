package com.claimit.claim;

public enum ClaimStatus {
    WAITING("Waiting for the finder"),
    ACCEPTED("Accepted"),
    DECLINED("Declined"),
    NOT_MINE("Not the right item"),
    RETURNED("Returned"),
    ENDED("Ended");

    private final String label;

    ClaimStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
