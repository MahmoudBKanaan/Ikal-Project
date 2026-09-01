package com.ikal.ops.common.time;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

/** UTC business clock whose offset can only be changed through the dev control plane. */
public final class AdjustableBusinessClock extends Clock {
    private final Clock base;
    private final AtomicLong offsetSeconds;

    public AdjustableBusinessClock() { this(Clock.systemUTC(), new AtomicLong()); }
    private AdjustableBusinessClock(Clock base, AtomicLong offsetSeconds) {
        this.base = Objects.requireNonNull(base, "base clock is required");
        this.offsetSeconds = Objects.requireNonNull(offsetSeconds, "offset is required");
    }

    @Override public ZoneId getZone() { return base.getZone(); }
    @Override public Clock withZone(ZoneId zone) {
        ZoneId requiredZone = Objects.requireNonNull(zone, "zone is required");
        if (requiredZone.equals(getZone())) return this;
        return new AdjustableBusinessClock(base.withZone(requiredZone), offsetSeconds);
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
