package com.claimit.account;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Counts attempts in a period of time. Kept in memory, so the counts start again when the app restarts. */
public final class AttemptLimit {

    private static final int CLEAN_UP_AT = 10_000;

    private record Count(int attempts, Instant until) {
    }

    private final int allowed;
    private final Duration period;
    private final Clock clock;
    private final Map<String, Count> counts = new ConcurrentHashMap<>();

    public AttemptLimit(int allowed, Duration period, Clock clock) {
        this.allowed = allowed;
        this.period = period;
        this.clock = clock;
    }

    public boolean isReached(String key) {
        Count count = counts.get(key);
        return count != null && clock.instant().isBefore(count.until()) && count.attempts() >= allowed;
    }

    public void add(String key) {
        Instant now = clock.instant();
        if (counts.size() >= CLEAN_UP_AT) {
            counts.values().removeIf(count -> !now.isBefore(count.until()));
        }
        counts.merge(key, new Count(1, now.plus(period)), (old, fresh) ->
                now.isBefore(old.until()) ? new Count(old.attempts() + 1, old.until()) : fresh);
    }

    public void forget(String key) {
        counts.remove(key);
    }
}
