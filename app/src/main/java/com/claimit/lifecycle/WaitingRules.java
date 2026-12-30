package com.claimit.lifecycle;

import java.time.LocalDate;

/** How long reports wait. Change the periods here after talking to a shopkeeper and the police. */
public final class WaitingRules {

    public static final int LOST_OPEN_DAYS = 60;
    public static final int FOUND_OPEN_DAYS = 90;
    static final int FOUND_REMINDER_AFTER_DAYS = 30;
    static final int DAYS_TO_REPLY = 7;
    static final int KEEP_DETAILS_DAYS = 30;
    static final int CLAIM_REMINDER_AFTER_DAYS = 7;
    static final int CLAIM_ENDS_AFTER_DAYS = 30;

    public enum Step { WAIT, ASK, CLOSE }

    private WaitingRules() {
    }

    /** At the end of 60 days the owner is asked whether to keep looking. No reply in a week closes it. */
    public static Step forLost(LocalDate openUntil, LocalDate askedOn, LocalDate today) {
        if (askedOn != null) {
            return today.isBefore(askedOn.plusDays(DAYS_TO_REPLY)) ? Step.WAIT : Step.CLOSE;
        }
        return today.isBefore(openUntil) ? Step.WAIT : Step.ASK;
    }

    /** After 30 days the finder is asked about the item. After 90 days the report closes. */
    public static Step forFound(LocalDate openUntil, LocalDate askedOn, LocalDate today) {
        if (!today.isBefore(openUntil)) {
            return Step.CLOSE;
        }
        LocalDate askFrom = openUntil.minusDays(FOUND_OPEN_DAYS - FOUND_REMINDER_AFTER_DAYS);
        return askedOn == null && !today.isBefore(askFrom) ? Step.ASK : Step.WAIT;
    }

    /** A claim that nobody moves on: a reminder after 7 days, the end after 30. Counted from its last step. */
    public static Step forClaim(LocalDate lastStep, LocalDate remindedOn, LocalDate today) {
        if (!today.isBefore(lastStep.plusDays(CLAIM_ENDS_AFTER_DAYS))) {
            return Step.CLOSE;
        }
        return remindedOn == null && !today.isBefore(lastStep.plusDays(CLAIM_REMINDER_AFTER_DAYS))
                ? Step.ASK : Step.WAIT;
    }

    /** Reports closed on or before this day lose their photo and private details. */
    public static LocalDate removeDetailsClosedBy(LocalDate today) {
        return today.minusDays(KEEP_DETAILS_DAYS);
    }
}
