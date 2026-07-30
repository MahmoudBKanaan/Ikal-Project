package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.IntegrationException.IntegrationFailureReason;
import com.ikal.ops.common.i18n.MessageCatalog;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link IntegrationException} (SKB §15.4, §28).
 *
 * <p><strong>Add {@code IntegrationException}.</strong>
 */
@Tag("unit")
class IntegrationExceptionTest {

    @Test
    void genericUsesStandardIntegrationErrorMessageKey() {
        IntegrationException exception = IntegrationException.generic();

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.INTEGRATION_ERROR));
        assertThat(exception.reason()).contains(IntegrationFailureReason.ERROR);
        assertThat(exception.messageKey()).isEmpty();
        assertThat(exception).isInstanceOf(RuntimeException.class);
        assertThat(exception.getMessage()).isEqualTo(ErrorCodes.messageKey(ErrorCodes.INTEGRATION_ERROR));
    }

    @Test
    void ofUsesReasonCatalogKey() {
        IntegrationException exception =
                IntegrationException.of(IntegrationFailureReason.PROVIDER_UNAVAILABLE);

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE);
        assertThat(exception.reason()).contains(IntegrationFailureReason.PROVIDER_UNAVAILABLE);
    }

    @Test
    void forMessageKeyUsesExplicitKey() {
        IntegrationException exception =
                IntegrationException.forMessageKey("integration.provider.timeout");

        assertThat(exception.resolvedMessageKey()).isEqualTo("integration.provider.timeout");
        assertThat(exception.messageKey()).contains("integration.provider.timeout");
        assertThat(exception.reason()).isEmpty();
    }

    @Test
    void convenienceFactoriesResolveExpectedKeys() {
        assertThat(IntegrationException.providerUnavailable().resolvedMessageKey())
                .isEqualTo(MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE);
        assertThat(IntegrationException.providerTimeout().resolvedMessageKey())
                .isEqualTo("integration.provider.timeout");
        assertThat(IntegrationException.webhookInvalidSignature().resolvedMessageKey())
                .isEqualTo(MessageCatalog.INTEGRATION_WEBHOOK_INVALID_SIGNATURE);
        assertThat(IntegrationException.webhookDuplicate().resolvedMessageKey())
                .isEqualTo("integration.webhook.duplicate");
        assertThat(IntegrationException.outboxRetryScheduled().resolvedMessageKey())
                .isEqualTo("integration.outbox.retry_scheduled");
    }

    @Test
    void forMessageKeyRejectsNullBlankAndUnsafeKeys() {
        assertThatThrownBy(() -> IntegrationException.forMessageKey(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> IntegrationException.forMessageKey(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> IntegrationException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> IntegrationException.forMessageKey("Integration.Error"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ofRejectsNullReason() {
        assertThatThrownBy(() -> IntegrationException.of(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void messageDoesNotExposeSecretsOrPayloads() {
        assertThat(IntegrationException.webhookInvalidSignature().getMessage())
                .isEqualTo(MessageCatalog.INTEGRATION_WEBHOOK_INVALID_SIGNATURE)
                .doesNotContain("password")
                .doesNotContain("token")
                .doesNotContain("signature=")
                .doesNotContain("Bearer");
    }

    @Test
    void allFailureReasonsHaveStableCatalogKeys() {
        for (IntegrationFailureReason reason : IntegrationFailureReason.values()) {
            assertThat(reason.messageKey())
                    .isNotBlank()
                    .matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");
            assertThat(IntegrationException.of(reason).resolvedMessageKey()).isEqualTo(reason.messageKey());
        }
    }
}
