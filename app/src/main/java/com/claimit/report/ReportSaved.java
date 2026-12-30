package com.claimit.report;

/** Sent when a report is added or opened again, so that matching can start. */
public record ReportSaved(Kind kind, Long id) {

    public enum Kind { LOST, FOUND }
}
