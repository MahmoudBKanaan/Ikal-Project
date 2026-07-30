package com.ikal.ops.customer.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerConsentHistoryTest {
    @Test
    void capturesImmutableGrantOrWithdrawalEvidence() {
        UUID customerId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        Instant occurredAt = Instant.parse("2026-07-14T12:00:00Z");
        CustomerConsent consent = new CustomerConsent(
                customerId, ConsentType.MARKETING, occurredAt, "MOBILE_APP");

        CustomerConsentHistory history = new CustomerConsentHistory(
                customerId, consent, ConsentType.MARKETING, ConsentHistoryAction.GRANTED,
                " MOBILE_APP ", occurredAt, actorId);

        assertThat(history.getCustomerId()).isEqualTo(customerId);
        assertThat(history.getType()).isEqualTo(ConsentType.MARKETING);
        assertThat(history.getAction()).isEqualTo(ConsentHistoryAction.GRANTED);
        assertThat(history.getSource()).isEqualTo("MOBILE_APP");
        assertThat(history.getOccurredAt()).isEqualTo(occurredAt);
        assertThat(history.getActorUserId()).isEqualTo(actorId);
        assertThat(CustomerConsentHistory.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(CustomerConsentHistory.class.getAnnotation(Table.class).name())
                .isEqualTo("customer_consent_history");
    }

    @Test
    void validatesCompleteSafeEvidence() {
        CustomerConsent consent = new CustomerConsent(
                UUID.randomUUID(), ConsentType.MARKETING, Instant.now(), "WEB");
        assertThatThrownBy(() -> new CustomerConsentHistory(
                        UUID.randomUUID(), consent, ConsentType.MARKETING,
                        ConsentHistoryAction.WITHDRAWN, " ", Instant.now(), UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("source is required");
        assertThatThrownBy(() -> new CustomerConsentHistory(
                        UUID.randomUUID(), consent, ConsentType.MARKETING,
                        ConsentHistoryAction.WITHDRAWN, "<script>x</script>",
                        Instant.now(), UUID.randomUUID()))
                .isInstanceOf(IllegalArgumentException.class).hasMessage("source is invalid");
    }
}
