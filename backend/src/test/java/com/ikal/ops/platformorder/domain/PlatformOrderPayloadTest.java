package com.ikal.ops.platformorder.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PlatformOrderPayloadTest {
    private static final String HASH = "a".repeat(64);

    @Test
    void capturesReceivedPayloadWithNullableIntegrationAccount() {
        UUID id = UUID.randomUUID();
        UUID channelId = UUID.randomUUID();

        PlatformOrderPayload payload = PlatformOrderPayload.received(
                id, channelId, null, " EXT-100 ", "{\"order\":100}", HASH);

        assertThat(payload.id()).isEqualTo(id);
        assertThat(payload.salesChannelId()).isEqualTo(channelId);
        assertThat(payload.integrationAccountId()).isNull();
        assertThat(payload.externalOrderId()).isEqualTo("EXT-100");
        assertThat(payload.restrictedRawPayloadJson()).isEqualTo("{\"order\":100}");
        assertThat(payload.status()).isEqualTo(PlatformPayloadStatus.RECEIVED);
        assertThat(payload.orderId()).isNull();
    }

    @Test
    void followsProcessingLifecycleAndBindsProcessedOrder() {
        PlatformOrderPayload payload = received();

        payload.markProcessing();
        UUID orderId = UUID.randomUUID();
        payload.markProcessed(orderId);

        assertThat(payload.status()).isEqualTo(PlatformPayloadStatus.PROCESSED);
        assertThat(payload.orderId()).isEqualTo(orderId);
        assertThatThrownBy(payload::markFailed)
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("payload cannot fail from PROCESSED");
    }

    @Test
    void permitsFailureOnlyBeforeAProcessingTerminalState() {
        PlatformOrderPayload received = received();
        received.markFailed();
        assertThat(received.status()).isEqualTo(PlatformPayloadStatus.FAILED);
        assertThatThrownBy(received::markProcessing).isInstanceOf(IllegalStateException.class);

        PlatformOrderPayload processing = received();
        processing.markProcessing();
        processing.markFailed();
        assertThat(processing.status()).isEqualTo(PlatformPayloadStatus.FAILED);
    }

    @Test
    void rejectsInvalidIdentityHashAndInconsistentProcessedState() {
        UUID id = UUID.randomUUID();
        UUID channel = UUID.randomUUID();
        assertThatThrownBy(() -> PlatformOrderPayload.received(
                id, channel, null, " ", "{}", HASH))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("externalOrderId is required");
        assertThatThrownBy(() -> PlatformOrderPayload.received(
                id, channel, null, "EXT-1", "{}", "not-a-hash"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("payloadHash must be a lowercase SHA-256 hash");
        assertThatThrownBy(() -> new PlatformOrderPayload(
                id, channel, null, "EXT-1", HASH, PlatformPayloadStatus.PROCESSED, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("processed payload requires orderId");
    }

    @Test
    void rawPayloadHasNoPublicAccessor() throws Exception {
        assertThat(Modifier.isPublic(PlatformOrderPayload.class
                .getDeclaredMethod("restrictedRawPayloadJson").getModifiers())).isFalse();
        assertThat(PlatformOrderPayload.class.getMethods())
                .noneMatch(method -> method.getName().equals("rawPayloadJson"));
    }

    @Test
    void mapsToPlatformPayloadTableWithBaseAuditAndOptimisticLocking() throws Exception {
        assertThat(PlatformOrderPayload.class.getSuperclass()).isEqualTo(BaseEntity.class);
        assertThat(PlatformOrderPayload.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(PlatformOrderPayload.class.getAnnotation(Table.class).name())
                .isEqualTo("platform_order_payloads");
        assertColumn("salesChannelId", "sales_channel_id", false, 255);
        assertColumn("integrationAccountId", "integration_account_id", true, 255);
        assertColumn("externalOrderId", "external_order_id", false, 255);
        assertColumn("rawPayloadJson", "raw_payload_json", false, 255);
        assertColumn("payloadHash", "payload_hash", false, 64);
        assertColumn("status", "status", false, 30);
        assertColumn("orderId", "order_id", true, 255);
        assertThat(PlatformOrderPayload.class.getDeclaredField("status")
                .getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(Modifier.isProtected(PlatformOrderPayload.class
                .getDeclaredConstructor().getModifiers())).isTrue();
    }

    private static PlatformOrderPayload received() {
        return PlatformOrderPayload.received(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                "EXT-1", "{}", HASH);
    }

    private static void assertColumn(String field, String name, boolean nullable, int length)
            throws Exception {
        Column column = PlatformOrderPayload.class.getDeclaredField(field)
                .getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(name);
        assertThat(column.nullable()).isEqualTo(nullable);
        assertThat(column.length()).isEqualTo(length);
    }
}
