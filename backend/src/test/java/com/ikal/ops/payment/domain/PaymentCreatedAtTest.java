package com.ikal.ops.payment.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.domain.BaseEntity;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class PaymentCreatedAtTest {
    @Test
    void assignsCreationTimestampThroughServerOwnedAuditLifecycle() {
        Payment payment = payment();
        UUID actorId = UUID.randomUUID();
        Instant before = Instant.now();

        payment.markCreated(actorId);

        assertThat(payment.getCreatedAt()).isBetween(before, Instant.now());
        assertThat(payment.getCreatedBy()).isEqualTo(actorId);
        assertThat(payment.getUpdatedAt()).isEqualTo(payment.getCreatedAt());
    }

    @Test
    void mapsCreatedAtAsRequiredImmutableTimestamp() throws Exception {
        Column column = BaseEntity.class.getDeclaredField("createdAt")
                .getAnnotation(Column.class);

        assertThat(column.name()).isEqualTo("created_at");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(Payment.class.getMethod("getCreatedAt").getReturnType())
                .isEqualTo(Instant.class);
        assertThat(Arrays.stream(Payment.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setCreatedAt", "changeCreatedAt", "updateCreatedAt");
    }

    @Test
    void databaseUsesTimezoneAwareServerTimestampDefault() throws Exception {
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V121__create_payments.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("created_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("updated_at TIMESTAMPTZ NOT NULL DEFAULT now()")
                .contains("ck_payments_updated_after_created CHECK (updated_at >= created_at)");
    }

    private static Payment payment() {
        return new Payment(UUID.randomUUID(), UUID.randomUUID(), PaymentMethod.CARD,
                new BigDecimal("10.0000"), "SAR", "Provider", "pay-1", null);
    }
}
