package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for localized not-found-or-access-denied text (SKB §15.4).
 *
 * <p><strong>Add localized not-found-or-access-denied responses.</strong>
 */
@Tag("unit")
class NotFoundOrAccessDeniedErrorLocalizerTest {

    private NotFoundOrAccessDeniedErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(
                "error.not_found_or_access_denied",
                Locale.ENGLISH,
                "The resource was not found or you do not have access.");
        source.addMessage(
                "error.not_found_or_access_denied",
                Locale.forLanguageTag("ar"),
                "لم يتم العثور على المورد أو لا تملك صلاحية الوصول.");
        source.addMessage(
                "order.not_found_or_access_denied",
                Locale.ENGLISH,
                "Order was not found or you do not have access.");
        source.addMessage(
                "order.not_found_or_access_denied",
                Locale.forLanguageTag("ar"),
                "لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.");
        localizer = new NotFoundOrAccessDeniedErrorLocalizer(new MessageService(source));
    }

    @Test
    void genericMessageIsLocalized() {
        assertThat(localizer.message(Locale.ENGLISH))
                .isEqualTo("The resource was not found or you do not have access.");
        assertThat(localizer.message(Locale.forLanguageTag("ar")))
                .isEqualTo("لم يتم العثور على المورد أو لا تملك صلاحية الوصول.");
        assertThat(localizer.messageAr()).isEqualTo("لم يتم العثور على المورد أو لا تملك صلاحية الوصول.");
    }

    @Test
    void resourceSpecificMessageIsLocalized() {
        assertThat(localizer.messageForResource("order", Locale.ENGLISH))
                .isEqualTo("Order was not found or you do not have access.");
        assertThat(localizer.messageForResource("order", Locale.forLanguageTag("ar")))
                .isEqualTo("لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.");
        assertThat(NotFoundOrAccessDeniedErrorLocalizer.messageKeyForResource("order"))
                .isEqualTo("order.not_found_or_access_denied");
    }

    @Test
    void unknownResourceFallsBackToGenericMessage() {
        assertThat(localizer.messageForResource("unknown_thing", Locale.ENGLISH))
                .isEqualTo("The resource was not found or you do not have access.");
    }

    @Test
    void toApiErrorFromGenericException() {
        ApiError error = localizer.toApiError(NotFoundOrAccessDeniedException.generic(), Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED);
        assertThat(error.message()).isEqualTo("The resource was not found or you do not have access.");
        assertThat(error.messageAr()).isEqualTo("لم يتم العثور على المورد أو لا تملك صلاحية الوصول.");
    }

    @Test
    void toApiErrorFromResourceExceptionUsesDomainCopy() {
        ApiError error =
                localizer.toApiError(NotFoundOrAccessDeniedException.forResource("order"), Locale.forLanguageTag("ar"));

        assertThat(error.code()).isEqualTo(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED);
        assertThat(error.message()).isEqualTo("لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.");
        assertThat(error.messageAr()).isEqualTo("لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.");
    }

    @Test
    void toApiErrorFromExplicitMessageKey() {
        ApiError error = localizer.toApiError(
                NotFoundOrAccessDeniedException.forMessageKey("order.not_found_or_access_denied"),
                Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("Order was not found or you do not have access.");
    }

    @Test
    void exceptionRejectsUnsafeResourceTokens() {
        assertThatThrownBy(() -> NotFoundOrAccessDeniedException.forResource("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fallsBackToEnglishWhenArabicMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(
                "error.not_found_or_access_denied",
                Locale.ENGLISH,
                "The resource was not found or you do not have access.");
        NotFoundOrAccessDeniedErrorLocalizer englishOnly =
                new NotFoundOrAccessDeniedErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.message(Locale.forLanguageTag("ar")))
                .isEqualTo("The resource was not found or you do not have access.");
    }
}
