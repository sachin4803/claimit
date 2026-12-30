package com.claimit.report;

public enum ReportStatus {
    OPEN("Open"),
    CLAIMED("Claim accepted"),
    RETURNED("Returned"),
    CLOSED("Closed");

    private final String label;

    ReportStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
