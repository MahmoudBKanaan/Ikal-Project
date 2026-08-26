package com.ikal.ops.integration;

import static org.assertj.core.api.Assertions.*;

import com.ikal.ops.integration.domain.*;
import com.ikal.ops.integration.dto.IntegrationManagementDtos.OutboxSummaryResponse;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.*;

@Tag("unit")
class IntegrationManagementDomainTest {
    @Test
    void failedEventCanBeRetriedAndDeadLetterMetadataIsExplicit() {
        Instant now = Instant.parse("2026-08-21T18:00:00Z");
        OutboxEvent event = new OutboxEvent("Order", UUID.randomUUID(), "Order.Created", "{}");
        event.claim(Instant.now().plusSeconds(1));
        event.scheduleRetry(Instant.now().plusSeconds(60));
        event.deadLetter("Provider rejected message", now);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.DEAD_LETTER);
        assertThat(event.getDeadLetterReason()).isEqualTo("Provider rejected message");
        assertThat(event.getDeadLetteredAt()).isEqualTo(now);
        assertThat(OutboxSummaryResponse.from(event).allowedActions()).containsExactly("RETRY");

        event.retryNow(now.plusSeconds(1));
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getDeadLetterReason()).isNull();
        assertThat(OutboxSummaryResponse.from(event).allowedActions())
                .containsExactly("DEAD_LETTER");
    }

    @Test
    void publishedEventCannotBeReconciledAgain() {
        OutboxEvent event = new OutboxEvent("Order", UUID.randomUUID(), "Order.Created", "{}");
        event.claim(Instant.now().plusSeconds(1));
        event.markPublished();
        assertThat(OutboxSummaryResponse.from(event).allowedActions()).isEmpty();
        assertThatThrownBy(() -> event.deadLetter("late failure", Instant.now()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> event.retryNow(Instant.now()))
                .isInstanceOf(IllegalStateException.class);
    }
}
