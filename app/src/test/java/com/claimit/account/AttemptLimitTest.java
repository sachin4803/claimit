package com.claimit.account;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class AttemptLimitTest {

    private static class TestClock extends Clock {

        private Instant now = Instant.parse("2027-01-12T10:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    @Test
    void stopsAfterTheLimitAndForgetsAfterThePeriod() {
        TestClock clock = new TestClock();
        AttemptLimit limit = new AttemptLimit(2, Duration.ofMinutes(15), clock);
        limit.add("a");
        assertFalse(limit.isReached("a"));
        limit.add("a");
        assertTrue(limit.isReached("a"));
        assertFalse(limit.isReached("b"));

        clock.now = clock.now.plus(Duration.ofMinutes(15));
        assertFalse(limit.isReached("a"));
        limit.add("a");
        assertFalse(limit.isReached("a"));
    }

    @Test
    void successClearsTheCount() {
        AttemptLimit limit = new AttemptLimit(1, Duration.ofMinutes(15), new TestClock());
        limit.add("a");
        limit.forget("a");
        assertFalse(limit.isReached("a"));
    }

    @Test
    void linkSecretsAreLongAndDifferent() {
        String secret = SecretLink.newSecret();
        assertEquals(43, secret.length());
        assertFalse(secret.equals(SecretLink.newSecret()));
        assertEquals(64, SecretLink.fingerprint(secret).length());
        assertEquals(SecretLink.fingerprint(secret), SecretLink.fingerprint(secret));
    }
}
