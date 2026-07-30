package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for localized access-denied error text (SKB §15.4).
 *
 * <p><strong>Add localized access denied responses.</strong>
 */
@Tag("unit")
class AccessDeniedErrorLocalizerTest {

    private AccessDeniedErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.access.denied", Locale.ENGLISH, "Access denied.");
        source.addMessage("error.access.denied", Locale.forLanguageTag("ar"), "تم رفض الوصول.");
        source.addMessage(MessageCatalog.SECURITY_PERMISSION_DENIED, Locale.ENGLISH, "You do not have permission to perform this action.");
        source.addMessage(
                MessageCatalog.SECURITY_PERMISSION_DENIED,
                Locale.forLanguageTag("ar"),
                "ليس لديك صلاحية لتنفيذ هذا الإجراء.");
        source.addMessage(MessageCatalog.SECURITY_SCOPE_DENIED, Locale.ENGLISH, "You do not have access to this resource scope.");
        source.addMessage(
                MessageCatalog.SECURITY_SCOPE_DENIED,
                Locale.forLanguageTag("ar"),
                "ليس لديك صلاحية الوصول إلى نطاق هذا المورد.");
        localizer = new AccessDeniedErrorLocalizer(new MessageService(source));
    }

    @Test
    void accessDeniedMessageIsLocalized() {
        assertThat(localizer.accessDeniedMessage(Locale.ENGLISH)).isEqualTo("Access denied.");
        assertThat(localizer.accessDeniedMessage(Locale.forLanguageTag("ar"))).isEqualTo("تم رفض الوصول.");
        assertThat(localizer.accessDeniedMessageAr()).isEqualTo("تم رفض الوصول.");
    }

    @Test
    void toApiErrorUsesStableCodeAndBilingualMessages() {
        ApiError error = localizer.toApiError(Locale.forLanguageTag("ar"));

        assertThat(error.code()).isEqualTo(ErrorCodes.SECURITY_ACCESS_DENIED);
        assertThat(error.message()).isEqualTo("تم رفض الوصول.");
        assertThat(error.messageAr()).isEqualTo("تم رفض الوصول.");
        assertThat(error.fieldErrors()).isEmpty();
    }

    @Test
    void toApiErrorEnglishStillPopulatesMessageAr() {
        ApiError error = localizer.toApiError(Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("Access denied.");
        assertThat(error.messageAr()).isEqualTo("تم رفض الوصول.");
    }

    @Test
    void permissionAndScopeHelpersAreLocalized() {
        assertThat(localizer.permissionDeniedMessage(Locale.forLanguageTag("ar")))
                .contains("صلاحية");
        assertThat(localizer.scopeDeniedMessage(Locale.ENGLISH)).contains("scope");
    }

    @Test
    void fallsBackToEnglishWhenArabicMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.access.denied", Locale.ENGLISH, "Access denied.");
        AccessDeniedErrorLocalizer englishOnly = new AccessDeniedErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.accessDeniedMessage(Locale.forLanguageTag("ar"))).isEqualTo("Access denied.");
    }
}
