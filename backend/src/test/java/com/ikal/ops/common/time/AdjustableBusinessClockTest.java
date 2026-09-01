package com.ikal.ops.common.time;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class AdjustableBusinessClockTest {
    @Test
    void supportsBusinessZoneViewsThatShareTheAdjustableOffset() {
        AdjustableBusinessClock clock = new AdjustableBusinessClock();
        Clock riyadhClock = clock.withZone(ZoneId.of("Asia/Riyadh"));
        Instant beforeAdvance = riyadhClock.instant();

        clock.advance(Duration.ofSeconds(5));

        assertThat(riyadhClock.getZone()).isEqualTo(ZoneId.of("Asia/Riyadh"));
        assertThat(Duration.between(beforeAdvance, riyadhClock.instant()))
                .isGreaterThanOrEqualTo(Duration.ofSeconds(5));
    }
}
