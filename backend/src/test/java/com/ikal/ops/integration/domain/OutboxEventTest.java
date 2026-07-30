package com.ikal.ops.integration.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Modifier;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OutboxEventTest {
    private static final Instant NOW = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void createsPendingEventReadyForFirstDelivery() {
        UUID aggregateId = UUID.randomUUID();
        OutboxEvent event = event(aggregateId);

        assertThat(event.getAggregateType()).isEqualTo("Order");
        assertThat(event.getAggregateId()).isEqualTo(aggregateId);
        assertThat(event.getEventType()).isEqualTo("Order.Created");
        assertThat(event.getPayloadJson()).isEqualTo("{\"orderNumber\":\"١٢٣\"}");
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getAttemptCount()).isZero();
        assertThat(event.getNextAttemptAt()).isEqualTo(NOW);
    }

    @Test
    void claimsAndPublishesExactlyOnce() {
        OutboxEvent event = event(UUID.randomUUID());
        event.claim(NOW);
        event.markPublished();

        assertThat(event.getAttemptCount()).isEqualTo(1);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(event.getNextAttemptAt()).isNull();
        assertThat(event.isTerminal()).isTrue();
        assertThatThrownBy(() -> event.claim(NOW.plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void schedulesRetryAndCountsEachDeliveryAttempt() {
        OutboxEvent event = event(UUID.randomUUID());
        event.claim(NOW);
        Instant retry = Instant.now().plusSeconds(3600);
        event.scheduleRetry(retry);

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThatThrownBy(() -> event.claim(retry.minusMillis(1)))
                .isInstanceOf(IllegalStateException.class).hasMessage("outbox event is not due");
        event.claim(retry);
        event.markDeadLetter();
        assertThat(event.getAttemptCount()).isEqualTo(2);
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.DEAD_LETTER);
        assertThat(event.isTerminal()).isTrue();
    }

    @Test
    void rejectsInvalidMetadataPayloadAndTransitions() {
        assertThatThrownBy(() -> new OutboxEvent("bad type", UUID.randomUUID(),
                "Order.Created", "{}", NOW)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("aggregateType is invalid");
        assertThatThrownBy(() -> new OutboxEvent("Order", UUID.randomUUID(),
                "Order.Created", " ", NOW)).isInstanceOf(IllegalArgumentException.class)
                .hasMessage("payloadJson is required");
        assertThatThrownBy(() -> event(UUID.randomUUID()).markPublished())
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("outbox event is not processing");
    }

    @Test
    void mapsToOutboxSchemaWithAuditAndOptimisticLocking() throws Exception {
        assertThat(OutboxEvent.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(OutboxEvent.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(OutboxEvent.class.getAnnotation(Table.class).name()).isEqualTo("outbox_events");
        assertColumn("aggregateType", "aggregate_type", false, 120, false);
        assertColumn("aggregateId", "aggregate_id", false, 255, false);
        assertColumn("eventType", "event_type", false, 160, false);
        assertColumn("payloadJson", "payload_json", false, 255, false);
        assertColumn("status", "status", false, 30, true);
        assertColumn("attemptCount", "attempt_count", false, 255, true);
        assertColumn("nextAttemptAt", "next_attempt_at", true, 255, true);
        assertThat(OutboxEvent.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(Modifier.isProtected(OutboxEvent.class.getDeclaredConstructor().getModifiers()))
                .isTrue();
    }

    private static OutboxEvent event(UUID aggregateId) {
        return new OutboxEvent("Order", aggregateId, "Order.Created",
                "{\"orderNumber\":\"١٢٣\"}", NOW);
    }

    private static void assertColumn(String field, String name, boolean nullable, int length,
            boolean updatable) throws Exception {
        Column column = OutboxEvent.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.length()).isEqualTo(length);
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
