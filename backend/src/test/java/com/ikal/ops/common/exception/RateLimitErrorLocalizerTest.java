package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ApiError;
import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.util.Locale;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Unit tests for localized rate-limit error text (SKB §15.4).
 *
 * <p><strong>Add localized rate-limit error responses.</strong>
 */
@Tag("unit")
class RateLimitErrorLocalizerTest {

    private RateLimitErrorLocalizer localizer;

    @BeforeEach
    void setUp() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.rate_limit.exceeded", Locale.ENGLISH, "Rate limit exceeded. Please try again later.");
        source.addMessage(
                "error.rate_limit.exceeded",
                Locale.forLanguageTag("ar"),
                "تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً.");
        source.addMessage(MessageCatalog.RATE_LIMIT_LOGIN, Locale.ENGLISH, "Too many login attempts. Please try again later.");
        source.addMessage(
                MessageCatalog.RATE_LIMIT_LOGIN,
                Locale.forLanguageTag("ar"),
                "محاولات تسجيل الدخول كثيرة جداً. يُرجى المحاولة لاحقاً.");
        source.addMessage(MessageCatalog.RATE_LIMIT_OTP, Locale.ENGLISH, "Too many verification code requests. Please try again later.");
        source.addMessage(
                MessageCatalog.RATE_LIMIT_OTP,
                Locale.forLanguageTag("ar"),
                "طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
        localizer = new RateLimitErrorLocalizer(new MessageService(source));
    }

    @Test
    void genericRateLimitMessageIsLocalized() {
        assertThat(localizer.rateLimitExceededMessage(Locale.ENGLISH))
                .isEqualTo("Rate limit exceeded. Please try again later.");
        assertThat(localizer.rateLimitExceededMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً.");
        assertThat(localizer.rateLimitExceededMessageAr())
                .isEqualTo("تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً.");
    }

    @Test
    void categorySpecificMessageIsLocalized() {
        assertThat(localizer.messageForCategory(RateLimitCategory.OTP, Locale.ENGLISH))
                .isEqualTo("Too many verification code requests. Please try again later.");
        assertThat(localizer.messageForCategory(RateLimitCategory.OTP, Locale.forLanguageTag("ar")))
                .isEqualTo("طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
    }

    @Test
    void unknownKeyFallsBackToGenericMessage() {
        assertThat(localizer.messageForKey("rate_limit.unknown_bucket", Locale.ENGLISH))
                .isEqualTo("Rate limit exceeded. Please try again later.");
    }

    @Test
    void toApiErrorFromGenericException() {
        ApiError error = localizer.toApiError(RateLimitException.generic(), Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.RATE_LIMIT_EXCEEDED);
        assertThat(error.message()).isEqualTo("Rate limit exceeded. Please try again later.");
        assertThat(error.messageAr()).isEqualTo("تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً.");
    }

    @Test
    void toApiErrorFromOtpUsesCategoryCopy() {
        ApiError error = localizer.toApiError(RateLimitException.otp(), Locale.forLanguageTag("ar"));

        assertThat(error.code()).isEqualTo(ErrorCodes.RATE_LIMIT_EXCEEDED);
        assertThat(error.message()).isEqualTo("طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
        assertThat(error.messageAr()).isEqualTo("طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
    }

    @Test
    void toApiErrorFromExplicitMessageKey() {
        ApiError error = localizer.toApiError(
                RateLimitException.forMessageKey(MessageCatalog.RATE_LIMIT_LOGIN), Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("Too many login attempts. Please try again later.");
        assertThat(error.messageAr()).isEqualTo("محاولات تسجيل الدخول كثيرة جداً. يُرجى المحاولة لاحقاً.");
    }

    @Test
    void toApiErrorEnglishStillPopulatesMessageAr() {
        ApiError error = localizer.toApiError(Locale.ENGLISH);

        assertThat(error.message()).isEqualTo("Rate limit exceeded. Please try again later.");
        assertThat(error.messageAr()).isEqualTo("تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً.");
    }

    @Test
    void toApiErrorFromCategoryUsesStableCode() {
        ApiError error = localizer.toApiError(RateLimitCategory.LOGIN, Locale.ENGLISH);

        assertThat(error.code()).isEqualTo(ErrorCodes.RATE_LIMIT_EXCEEDED);
        assertThat(error.message()).isEqualTo("Too many login attempts. Please try again later.");
    }

    @Test
    void exceptionRejectsUnsafeMessageKeys() {
        assertThatThrownBy(() -> RateLimitException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void fallsBackToEnglishWhenArabicMissing() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.rate_limit.exceeded", Locale.ENGLISH, "Rate limit exceeded. Please try again later.");
        RateLimitErrorLocalizer englishOnly = new RateLimitErrorLocalizer(new MessageService(source));

        assertThat(englishOnly.rateLimitExceededMessage(Locale.forLanguageTag("ar")))
                .isEqualTo("Rate limit exceeded. Please try again later.");
    }

    @Test
    void convenienceFactoriesResolveExpectedKeys() {
        assertThat(RateLimitException.login().resolvedMessageKey()).isEqualTo(MessageCatalog.RATE_LIMIT_LOGIN);
        assertThat(RateLimitException.otp().resolvedMessageKey()).isEqualTo(MessageCatalog.RATE_LIMIT_OTP);
        assertThat(RateLimitException.publicForm().resolvedMessageKey())
                .isEqualTo(MessageCatalog.RATE_LIMIT_PUBLIC_FORM);
        assertThat(RateLimitException.fileUpload().resolvedMessageKey())
                .isEqualTo(MessageCatalog.RATE_LIMIT_FILE_UPLOAD);
        assertThat(RateLimitException.passwordReset().resolvedMessageKey())
                .isEqualTo("rate_limit.password_reset");
    }
}
