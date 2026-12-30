package com.claimit.lifecycle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.claimit.lifecycle.WaitingRules.Step;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class WaitingRulesTest {

    private static final LocalDate START = LocalDate.of(2027, 1, 1);

    @Test
    void lostReportAsksAfterSixtyDaysAndClosesWithoutAReply() {
        LocalDate openUntil = START.plusDays(60);
        assertEquals(Step.WAIT, WaitingRules.forLost(openUntil, null, START.plusDays(59)));
        assertEquals(Step.ASK, WaitingRules.forLost(openUntil, null, START.plusDays(60)));
        assertEquals(Step.WAIT, WaitingRules.forLost(openUntil, START.plusDays(60), START.plusDays(66)));
        assertEquals(Step.CLOSE, WaitingRules.forLost(openUntil, START.plusDays(60), START.plusDays(67)));
    }

    @Test
    void claimGetsOneReminderAndThenEnds() {
        assertEquals(Step.WAIT, WaitingRules.forClaim(START, null, START.plusDays(6)));
        assertEquals(Step.ASK, WaitingRules.forClaim(START, null, START.plusDays(7)));
        assertEquals(Step.WAIT, WaitingRules.forClaim(START, START.plusDays(7), START.plusDays(29)));
        assertEquals(Step.CLOSE, WaitingRules.forClaim(START, START.plusDays(7), START.plusDays(30)));
    }

    @Test
    void foundReportAsksOnceAfterThirtyDaysAndClosesAfterNinety() {
        LocalDate openUntil = START.plusDays(90);
        assertEquals(Step.WAIT, WaitingRules.forFound(openUntil, null, START.plusDays(29)));
        assertEquals(Step.ASK, WaitingRules.forFound(openUntil, null, START.plusDays(30)));
        assertEquals(Step.WAIT, WaitingRules.forFound(openUntil, START.plusDays(30), START.plusDays(89)));
        assertEquals(Step.CLOSE, WaitingRules.forFound(openUntil, START.plusDays(30), START.plusDays(90)));
    }
}
