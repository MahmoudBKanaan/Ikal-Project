package com.ikal.ops.support;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.UUID;
import org.junit.jupiter.api.Tag;

@Tag("unit")
public abstract class BaseUnitTest {

    protected static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    protected UUID newId() {
        return UUID.randomUUID();
    }

    protected Instant fixedNow() {
        return Instant.now(FIXED_CLOCK);
    }

    protected void assertUnmodifiable(Collection<?> collection) {
        assertThatThrownBy(() -> collection.clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
