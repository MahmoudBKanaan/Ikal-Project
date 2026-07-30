package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add {@code NotFoundOrAccessDeniedException}.
 *
 * <p>SKB §9.3 / §13.5 / §15.4 — scoped resource misses use a dedicated anti-enumeration exception.
 */
@Tag("unit")
class NotFoundOrAccessDeniedExceptionArchitectureTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path EXCEPTION = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "exception",
            "NotFoundOrAccessDeniedException.java");
    private static final Path LOCALIZER = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "common",
            "exception",
            "NotFoundOrAccessDeniedErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentNotFoundOrAccessDeniedException() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("NotFoundOrAccessDeniedException")
                .contains("NotFoundOrAccessDeniedErrorLocalizer")
                .contains("HttpStatus.NOT_FOUND");

        assertThat(exception)
                .contains("Add {@code NotFoundOrAccessDeniedException}")
                .contains("forResource")
                .contains("forMessageKey")
                .contains("generic")
                .contains("resolvedMessageKey");

        assertThat(localizer)
                .contains("NotFoundOrAccessDeniedException")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### NotFoundOrAccessDeniedException (mandatory)")
                .contains("**Add `NotFoundOrAccessDeniedException`.**")
                .contains("resource.not_found_or_access_denied");
    }

    @Test
    void should_resolveStableApiCodeAndMessageKeys() {
        assertThat(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED).isEqualTo("resource.not_found_or_access_denied");
        assertThat(NotFoundOrAccessDeniedException.generic().resolvedMessageKey())
                .isEqualTo(ErrorCodes.messageKey(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED));
        assertThat(NotFoundOrAccessDeniedException.forResource("order").resolvedMessageKey())
                .isEqualTo("order.not_found_or_access_denied");
    }
}
