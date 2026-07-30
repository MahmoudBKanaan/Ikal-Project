package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.i18n.MessageCatalog;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add {@code IntegrationException}.
 *
 * <p>SKB §15.4 / §28 — external integration failures use a dedicated exception type.
 */
@Tag("unit")
class IntegrationExceptionArchitectureTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "IntegrationException.java");
    private static final Path LOCALIZER = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "exception",
            "IntegrationErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentIntegrationException() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("IntegrationException")
                .contains("IntegrationErrorLocalizer")
                .contains("HttpStatus.BAD_GATEWAY");

        assertThat(exception)
                .contains("Add {@code IntegrationException}")
                .contains("IntegrationFailureReason")
                .contains("providerUnavailable")
                .contains("forMessageKey")
                .contains("generic")
                .contains("resolvedMessageKey");

        assertThat(localizer)
                .contains("IntegrationException")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### IntegrationException (mandatory)")
                .contains("**Add `IntegrationException`.**")
                .contains("integration.error");
    }

    @Test
    void should_resolveStableApiCodeAndMessageKeys() {
        assertThat(ErrorCodes.INTEGRATION_ERROR).isEqualTo("integration.error");
        assertThat(IntegrationException.generic().resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.INTEGRATION_ERROR));
        assertThat(IntegrationException.providerUnavailable().resolvedMessageKey())
                .isEqualTo(MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE);
    }
}
