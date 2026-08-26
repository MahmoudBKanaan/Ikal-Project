package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.BusinessRuleException.BusinessRuleViolation;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for localized business-rule error text (SKB §15.4).
 *
 * <p><strong>Add {@code BusinessRuleException}.</strong>
 */
@Tag("unit")
class BusinessRuleErrorLocalizerTest {

    private BusinessRuleErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(
                "error.business.rule_violation", Locale.ENGLISH, "The request violates a business rule.");
        source.addMessage(
                "error.business.rule_violation",
                Locale.forLanguageTag("ar"),
                "ينتهك الطلب قاعدة عمل.");
        source.addMessage(
                MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION,
                Locale.ENGLISH,
                "This status transition is not allowed.");
        source.addMessage(
                MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION,
                Locale.forLanguageTag("ar"),
                "هذا الانتقال في الحالة غير مسموح.");
        source.addMessage(
                MessageCatalog.BUSINESS_PRICING_CLIENT_TOTAL_REJECTED,
                Locale.ENGLISH,
                "Client-provided totals are not accepted. Prices are calculated by the server.");
        source.addMessage(
                MessageCatalog.BUSINESS_PRICING_CLIENT_TOTAL_REJECTED,
                Locale.forLanguageTag("ar"),
                "لا تُقبل الإجماليات المرسلة من العميل. تُحسب الأسعار من الخادم.");
        source.addMessage(
                "business.delivery.not_available",
                Locale.ENGLISH,
                "You cannot complete the order because your delivery address is outside the service zone.");
        source.addMessage(
                "business.delivery.not_available",
                Locale.forLanguageTag("ar"),
                "لا يمكنك إكمال الطلب لأن عنوان التوصيل الخاص بك خارج نطاق الخدمة.");
        localizer = new BusinessRuleErrorLocalizer(new MessageService(source));
    }

    @Test
    void genericMessageIsLocalized() {
        assertThat(localizer.businessRuleViolationMessage(Locale.ENGLISH))
                .isEqualTo("The request violates a business rule.");
        assertThat(localizer.businessRuleViolationMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("ينتهك الطلب قاعدة عمل.");
        assertThat(localizer.businessRuleViolationMessageAr()).isEqualTo("ينتهك الطلب قاعدة عمل.");
    }

    @Test
    void violationSpecificMessageIsLocalized() {
        assertThat(localizer.messageForViolation(BusinessRuleViolation.INVALID_TRANSITION, Locale.ENGLISH))
                .isEqualTo("This status transition is not allowed.");
        assertThat(localizer.messageForViolation(
                        BusinessRuleViolation.INVALID_TRANSITION, Locale.forLanguageTag("ar")))
                .isEqualTo("هذا الانتقال في الحالة غير مسموح.");
    }

    @Test
    void unknownKeyFallsBackToGenericMessage() {
        assertThat(localizer.messageForKey("business.unknown.rule", Locale.ENGLISH))
                .isEqualTo("The request violates a business rule.");
    }

    @Test
    void toApiErrorFromGenericException() {
        ApiError error = localizer.toApiError(BusinessRuleException.generic(), Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.BUSINESS_RULE_VIOLATION);
        assertThat(error.message()).isEqualTo("The request violates a business rule.");
        assertThat(error.messageAr()).isEqualTo("ينتهك الطلب قاعدة عمل.");
    }

    @Test
    void toApiErrorFromInvalidTransitionUsesViolationCopy() {
        ApiError error =
                localizer.toApiError(BusinessRuleException.invalidTransition(), Locale.forLanguageTag("ar"));

        assertThat(error.code()).isEqualTo(ErrorCodes.BUSINESS_RULE_VIOLATION);
        assertThat(error.message()).isEqualTo("هذا الانتقال في الحالة غير مسموح.");
        assertThat(error.messageAr()).isEqualTo("هذا الانتقال في الحالة غير مسموح.");
    }

    @Test
    void duplicateIdentifierIncludesItsSpecificField() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.business.rule_violation", Locale.ENGLISH, "Business rule failed.");
        source.addMessage("business.duplicate.email", Locale.ENGLISH, "Email already used.");
        source.addMessage(
                "business.duplicate.email", Locale.forLanguageTag("ar"), "البريد الإلكتروني مستخدم.");
        BusinessRuleErrorLocalizer duplicateLocalizer =
                new BusinessRuleErrorLocalizer(new MessageService(source));

        ApiError error = duplicateLocalizer.toApiError(BusinessRuleException.duplicateEmail(), Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("Email already used.");
        assertThat(error.fieldErrors()).singleElement().satisfies(field -> {
            assertThat(field.field()).isEqualTo("email");
            assertThat(field.code()).isEqualTo("AlreadyUsed");
            assertThat(field.message()).isEqualTo("Email already used.");
        });
    }

    @Test
    void toApiErrorFromExplicitMessageKey() {
        ApiError error = localizer.toApiError(
                BusinessRuleException.forMessageKey(MessageCatalog.BUSINESS_PRICING_CLIENT_TOTAL_REJECTED),
                Locale.ENGLISH);

        assertThat(error.message())
                .isEqualTo("Client-provided totals are not accepted. Prices are calculated by the server.");
    }

    @Test
    void deliveryZoneRejectionHasStableCodeAndRequestedBilingualCopy() {
        ApiError english = localizer.toApiError(
                BusinessRuleException.forMessageKey("business.delivery.not_available"),
                Locale.ENGLISH);
        ApiError arabic = localizer.toApiError(
                BusinessRuleException.forMessageKey("business.delivery.not_available"),
                Locale.forLanguageTag("ar"));

        assertThat(english.code()).isEqualTo(ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE);
        assertThat(english.message()).isEqualTo(
                "You cannot complete the order because your delivery address is outside the service zone.");
        assertThat(english.messageAr()).isEqualTo(
                "لا يمكنك إكمال الطلب لأن عنوان التوصيل الخاص بك خارج نطاق الخدمة.");
        assertThat(arabic.code()).isEqualTo(ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE);
        assertThat(arabic.message()).isEqualTo(
                "لا يمكنك إكمال الطلب لأن عنوان التوصيل الخاص بك خارج نطاق الخدمة.");
    }

    @Test
    void toApiErrorEnglishStillPopulatesMessageAr() {
        ApiError error = localizer.toApiError(Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("The request violates a business rule.");
        assertThat(error.messageAr()).isEqualTo("ينتهك الطلب قاعدة عمل.");
    }

    @Test
    void fallsBackToEnglishWhenArabicMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(
                "error.business.rule_violation", Locale.ENGLISH, "The request violates a business rule.");
        BusinessRuleErrorLocalizer englishOnly = new BusinessRuleErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.businessRuleViolationMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("The request violates a business rule.");
    }
}
