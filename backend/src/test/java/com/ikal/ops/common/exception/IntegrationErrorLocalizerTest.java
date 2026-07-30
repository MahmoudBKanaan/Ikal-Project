package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.IntegrationException.IntegrationFailureReason;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for localized integration error text (SKB §15.4).
 *
 * <p><strong>Add localized integration error responses.</strong>
 */
@Tag("unit")
class IntegrationErrorLocalizerTest {

    private IntegrationErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.integration.error", Locale.ENGLISH, "An external integration error occurred.");
        source.addMessage(
                "error.integration.error",
                Locale.forLanguageTag("ar"),
                "حدث خطأ في التكامل الخارجي.");
        source.addMessage(
                MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE,
                Locale.ENGLISH,
                "The external provider is temporarily unavailable.");
        source.addMessage(
                MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE,
                Locale.forLanguageTag("ar"),
                "مزود الخدمة الخارجي غير متاح مؤقتاً.");
        source.addMessage(
                "integration.provider.timeout",
                Locale.ENGLISH,
                "The external provider did not respond in time.");
        source.addMessage(
                "integration.provider.timeout",
                Locale.forLanguageTag("ar"),
                "لم يستجب مزود الخدمة الخارجي في الوقت المحدد.");
        localizer = new IntegrationErrorLocalizer(new MessageService(source));
    }

    @Test
    void genericIntegrationMessageIsLocalized() {
        assertThat(localizer.integrationErrorMessage(Locale.ENGLISH))
                .isEqualTo("An external integration error occurred.");
        assertThat(localizer.integrationErrorMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("حدث خطأ في التكامل الخارجي.");
        assertThat(localizer.integrationErrorMessageAr()).isEqualTo("حدث خطأ في التكامل الخارجي.");
    }

    @Test
    void reasonSpecificMessageIsLocalized() {
        assertThat(localizer.messageForReason(IntegrationFailureReason.PROVIDER_UNAVAILABLE, Locale.ENGLISH))
                .isEqualTo("The external provider is temporarily unavailable.");
        assertThat(localizer.messageForReason(
                        IntegrationFailureReason.PROVIDER_UNAVAILABLE, Locale.forLanguageTag("ar")))
                .isEqualTo("مزود الخدمة الخارجي غير متاح مؤقتاً.");
    }

    @Test
    void unknownKeyFallsBackToGenericMessage() {
        assertThat(localizer.messageForKey("integration.provider.unknown", Locale.ENGLISH))
                .isEqualTo("An external integration error occurred.");
    }

    @Test
    void toApiErrorFromGenericException() {
        ApiError error = localizer.toApiError(IntegrationException.generic(), Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.INTEGRATION_ERROR);
        assertThat(error.message()).isEqualTo("An external integration error occurred.");
        assertThat(error.messageAr()).isEqualTo("حدث خطأ في التكامل الخارجي.");
    }

    @Test
    void toApiErrorFromProviderUnavailableUsesReasonCopy() {
        ApiError error =
                localizer.toApiError(IntegrationException.providerUnavailable(), Locale.forLanguageTag("ar"));

        assertThat(error.code()).isEqualTo(ErrorCodes.INTEGRATION_ERROR);
        assertThat(error.message()).isEqualTo("مزود الخدمة الخارجي غير متاح مؤقتاً.");
        assertThat(error.messageAr()).isEqualTo("مزود الخدمة الخارجي غير متاح مؤقتاً.");
    }

    @Test
    void toApiErrorFromExplicitMessageKey() {
        ApiError error = localizer.toApiError(
                IntegrationException.forMessageKey("integration.provider.timeout"), Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("The external provider did not respond in time.");
        assertThat(error.messageAr()).isEqualTo("لم يستجب مزود الخدمة الخارجي في الوقت المحدد.");
    }

    @Test
    void toApiErrorEnglishStillPopulatesMessageAr() {
        ApiError error = localizer.toApiError(Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("An external integration error occurred.");
        assertThat(error.messageAr()).isEqualTo("حدث خطأ في التكامل الخارجي.");
    }

    @Test
    void toApiErrorFromReasonUsesStableCode() {
        ApiError error = localizer.toApiError(IntegrationFailureReason.PROVIDER_TIMEOUT, Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.INTEGRATION_ERROR);
        assertThat(error.message()).isEqualTo("The external provider did not respond in time.");
    }

    @Test
    void exceptionRejectsUnsafeMessageKeys() {
        assertThatThrownBy(() -> IntegrationException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fallsBackToEnglishWhenArabicMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.integration.error", Locale.ENGLISH, "An external integration error occurred.");
        IntegrationErrorLocalizer englishOnly = new IntegrationErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.integrationErrorMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("An external integration error occurred.");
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
}
