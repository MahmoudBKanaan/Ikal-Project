package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add {@code RateLimitException}.
 *
 * <p>SKB §9.2 / §15.4 — rate-limit failures use a dedicated exception type.
 */
@Tag("unit")
class RateLimitExceptionArchitectureTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "RateLimitException.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "RateLimitErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentRateLimitException() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("RateLimitException")
                .contains("RateLimitErrorLocalizer")
                .contains("HttpStatus.TOO_MANY_REQUESTS");

        assertThat(exception)
                .contains("Add {@code RateLimitException}")
                .contains("RateLimitCategory")
                .contains("login")
                .contains("otp")
                .contains("forMessageKey")
                .contains("generic")
                .contains("resolvedMessageKey");

        assertThat(localizer)
                .contains("RateLimitException")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### RateLimitException (mandatory)")
                .contains("**Add `RateLimitException`.**")
                .contains("rate_limit.exceeded");
    }

    @Test
    void should_resolveStableApiCodeAndMessageKeys() {
        assertThat(ErrorCodes.RATE_LIMIT_EXCEEDED).isEqualTo("rate_limit.exceeded");
        assertThat(RateLimitException.generic().resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED));
        assertThat(RateLimitException.otp().resolvedMessageKey()).isEqualTo(MessageCatalog.RATE_LIMIT_OTP);
    }
}
