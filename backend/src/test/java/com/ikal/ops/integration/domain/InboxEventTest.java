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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class InboxEventTest {
    private static final String HASH = "a".repeat(64);
    private static final Instant RECEIVED_AT = Instant.parse("2026-07-14T10:00:00Z");

    @Test
    void capturesNormalizedExternalIdentityAndPayloadFingerprint() {
        InboxEvent event = new InboxEvent(" hungerstation ", " evt-١٢٣ ", HASH, RECEIVED_AT);

        assertThat(event.getProvider()).isEqualTo("HUNGERSTATION");
        assertThat(event.getExternalEventId()).isEqualTo("evt-١٢٣");
        assertThat(event.getPayloadHash()).isEqualTo(HASH);
        assertThat(event.getStatus()).isEqualTo(InboxStatus.RECEIVED);
        assertThat(event.getReceivedAt()).isEqualTo(RECEIVED_AT);
        assertThat(event.hasPayloadHash(HASH)).isTrue();
    }

    @Test
    void supportsFailureRetryAndOneTerminalSuccess() {
        InboxEvent event = event();
        event.markProcessing();
        event.markFailed();
        event.markProcessing();
        event.markProcessed();

        assertThat(event.getStatus()).isEqualTo(InboxStatus.PROCESSED);
        assertThat(event.isTerminal()).isTrue();
        assertThatThrownBy(event::markProcessing).isInstanceOf(IllegalStateException.class)
                .hasMessage("inbox event cannot process from PROCESSED");
    }

    @Test
    void rejectsInvalidIdentityHashAndStateTransitions() {
        assertThatThrownBy(() -> new InboxEvent("bad provider", "evt-1", HASH, RECEIVED_AT))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("provider is invalid");
        assertThatThrownBy(() -> new InboxEvent("PROVIDER", "evt-1", "bad", RECEIVED_AT))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("payloadHash must be a lowercase SHA-256 hash");
        assertThatThrownBy(event()::markProcessed).isInstanceOf(IllegalStateException.class)
                .hasMessage("inbox event is not processing");
    }

    @Test
    void detectsSameExternalIdentityWithChangedContentHash() {
        InboxEvent event = event();
        assertThat(event.hasPayloadHash("b".repeat(64))).isFalse();
    }

    @Test
    void mapsToInboxSchemaWithImmutableIdentityAndAuditFields() throws Exception {
        assertThat(InboxEvent.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(InboxEvent.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(InboxEvent.class.getAnnotation(Table.class).name()).isEqualTo("inbox_events");
        assertColumn("provider", "provider", false, 80, false);
        assertColumn("externalEventId", "external_event_id", false, 255, false);
        assertColumn("payloadHash", "payload_hash", false, 64, false);
        assertColumn("status", "status", false, 30, true);
        assertColumn("receivedAt", "received_at", false, 255, false);
        assertThat(InboxEvent.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(Modifier.isProtected(InboxEvent.class.getDeclaredConstructor().getModifiers()))
                .isTrue();
    }

    private static InboxEvent event() {
        return new InboxEvent("PROVIDER", "evt-1", HASH, RECEIVED_AT);
    }

    private static void assertColumn(String field, String name, boolean nullable, int length,
            boolean updatable) throws Exception {
        Column column = InboxEvent.class.getDeclaredField(field).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.length()).isEqualTo(length);
        assertThat(column.updatable()).isEqualTo(updatable);
    }
}
