package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.RateLimitException.RateLimitCategory;
import com.ikal.ops.common.i18n.MessageCatalog;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link RateLimitException} (SKB §9.2, §15.4).
 *
 * <p><strong>Add {@code RateLimitException}.</strong>
 */
@Tag("unit")
class RateLimitExceptionTest {

    @Test
    void genericUsesStandardRateLimitExceededMessageKey() {
        RateLimitException exception = RateLimitException.generic();

        assertThat(exception.resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED));
        assertThat(exception.category()).contains(RateLimitCategory.GENERIC);
        assertThat(exception.messageKey()).isEmpty();
        assertThat(exception).isInstanceOf(RuntimeException.class);
        assertThat(exception.getMessage()).isEqualTo(ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED));
    }

    @Test
    void ofUsesCategoryCatalogKey() {
        RateLimitException exception = RateLimitException.of(RateLimitCategory.OTP);

        assertThat(exception.resolvedMessageKey()).isEqualTo(MessageCatalog.RATE_LIMIT_OTP);
        assertThat(exception.category()).contains(RateLimitCategory.OTP);
    }

    @Test
    void forMessageKeyUsesExplicitKey() {
        RateLimitException exception = RateLimitException.forMessageKey("rate_limit.login");

        assertThat(exception.resolvedMessageKey()).isEqualTo("rate_limit.login");
        assertThat(exception.messageKey()).contains("rate_limit.login");
        assertThat(exception.category()).isEmpty();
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
        assertThat(RateLimitException.genericRetry().resolvedMessageKey()).isEqualTo("rate_limit.generic");
    }

    @Test
    void forMessageKeyRejectsNullBlankAndUnsafeKeys() {
        assertThatThrownBy(() -> RateLimitException.forMessageKey(null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> RateLimitException.forMessageKey(" "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RateLimitException.forMessageKey("../secret"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RateLimitException.forMessageKey("Rate.Limit"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void ofRejectsNullCategory() {
        assertThatThrownBy(() -> RateLimitException.of(null)).isInstanceOf(NullPointerException.class);
    }

    @Test
    void messageDoesNotExposeBucketsOrFingerprints() {
        assertThat(RateLimitException.login().getMessage())
                .isEqualTo(MessageCatalog.RATE_LIMIT_LOGIN)
                .doesNotContain("bucket")
                .doesNotContain("ip=")
                .doesNotContain("remaining")
                .doesNotContain("password")
                .doesNotContain("token");
    }

    @Test
    void allCategoriesHaveStableCatalogKeys() {
        for (RateLimitCategory category : RateLimitCategory.values()) {
            assertThat(category.messageKey())
                    .isNotBlank()
                    .matches("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");
            assertThat(RateLimitException.of(category).resolvedMessageKey()).isEqualTo(category.messageKey());
        }
    }
}
