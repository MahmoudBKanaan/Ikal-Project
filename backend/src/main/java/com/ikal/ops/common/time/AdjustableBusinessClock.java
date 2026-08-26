package com.ikal.ops.common.time;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/** UTC business clock whose offset can only be changed through the dev control plane. */
public final class AdjustableBusinessClock extends Clock {
    private final Clock base;
    private final AtomicLong offsetSeconds = new AtomicLong();

    public AdjustableBusinessClock() { this(Clock.systemUTC()); }
    private AdjustableBusinessClock(Clock base) { this.base = base; }

    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) {
        if (!ZoneOffset.UTC.equals(Objects.requireNonNull(zone))) {
            throw new IllegalArgumentException("business clock is UTC-only");
        }
        return this;
    }
    @Override public Instant instant() { return base.instant().plusSeconds(offsetSeconds.get()); }

    public long advance(Duration duration) {
        Objects.requireNonNull(duration, "duration is required");
        long seconds = duration.getSeconds();
        if (seconds < 1) throw new IllegalArgumentException("advance duration must be positive");
        return offsetSeconds.addAndGet(seconds);
    }
    public void setOffsetSeconds(long seconds) {
        if (seconds < 0) throw new IllegalArgumentException("clock offset cannot be negative");
        offsetSeconds.set(seconds);
    }
    public void reset() { offsetSeconds.set(0); }
    public long offsetSeconds() { return offsetSeconds.get(); }
}
