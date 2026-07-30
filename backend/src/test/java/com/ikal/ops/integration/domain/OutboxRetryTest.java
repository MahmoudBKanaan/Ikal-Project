package com.ikal.ops.integration.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OutboxRetryTest {
    private static final Instant FIRST_DUE = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void failedAttemptIsNotClaimableBeforeScheduledRetry() {
        OutboxEvent event = event();
        event.claim(FIRST_DUE);
        Instant failedAt = FIRST_DUE.plusSeconds(5);
        Instant retryAt = failedAt.plusSeconds(60);
        event.scheduleRetry(failedAt, retryAt);

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(event.getAttemptCount()).isEqualTo(1);
        assertThat(event.getNextAttemptAt()).isEqualTo(retryAt);
        assertThatThrownBy(() -> event.claim(retryAt.minusNanos(1)))
                .isInstanceOf(IllegalStateException.class).hasMessage("outbox event is not due");
        event.claim(retryAt);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PROCESSING);
        assertThat(event.getAttemptCount()).isEqualTo(2);
    }

    @Test
    void eachActualClaimIncrementsAttemptExactlyOnceAcrossRepeatedRetries() {
        OutboxEvent event = event();
        Instant due = FIRST_DUE;
        for (int expectedAttempt = 1; expectedAttempt <= 3; expectedAttempt++) {
            event.claim(due);
            assertThat(event.getAttemptCount()).isEqualTo(expectedAttempt);
            Instant failedAt = due.plusSeconds(1);
            due = failedAt.plusSeconds(30);
            event.scheduleRetry(failedAt, due);
            assertThat(event.getAttemptCount()).isEqualTo(expectedAttempt);
        }
        event.claim(due);
        event.markPublished();
        assertThat(event.getAttemptCount()).isEqualTo(4);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event.getNextAttemptAt()).isNull();
    }

    @Test
    void retryMustBeStrictlyAfterFailureTime() {
        OutboxEvent event = event();
        event.claim(FIRST_DUE);
        Instant failedAt = FIRST_DUE.plusSeconds(1);

        assertThatThrownBy(() -> event.scheduleRetry(failedAt, failedAt))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nextAttemptAt must be in the future");
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PROCESSING);
        assertThat(event.getNextAttemptAt()).isNull();
    }

    @Test
    void publishedAndDeadLetterEventsCanNeverBeRetried() {
        OutboxEvent published = event();
        published.claim(FIRST_DUE);
        published.markPublished();
        assertThatThrownBy(() -> published.scheduleRetry(
                FIRST_DUE.plusSeconds(1), FIRST_DUE.plusSeconds(2)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("outbox event is not processing");

        OutboxEvent deadLetter = event();
        deadLetter.claim(FIRST_DUE);
        deadLetter.markDeadLetter();
        assertThatThrownBy(() -> deadLetter.claim(FIRST_DUE.plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("outbox event is not available for processing");
    }

    private static OutboxEvent event() {
        return new OutboxEvent("Order", UUID.randomUUID(), "Order.Created", "{}", FIRST_DUE);
    }
}
