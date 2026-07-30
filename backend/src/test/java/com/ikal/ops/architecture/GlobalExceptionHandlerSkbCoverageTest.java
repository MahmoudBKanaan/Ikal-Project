package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Update {@code GlobalExceptionHandler} to handle all SKB v3 exception types.
 *
 * <p>SKB §15.4 — validation, access denied, authentication, not found, business rule, integration,
 * upload, rate limit, unexpected.
 */
@Tag("unit")
class GlobalExceptionHandlerSkbCoverageTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentAndHandleAllSkbV3ExceptionTypes() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("Update {@code GlobalExceptionHandler} to handle all SKB v3 exception types")
                .contains("MethodArgumentNotValidException")
                .contains("ConstraintViolationException")
                .contains("AccessDeniedException")
                .contains("AuthenticationException")
                .contains("NotFoundOrAccessDeniedException")
                .contains("BusinessRuleException")
                .contains("IntegrationException")
                .contains("UploadException")
                .contains("RateLimitException")
                .contains("IllegalArgumentException")
                .contains("@ExceptionHandler(Exception.class)")
                .contains("HttpStatus.UNAUTHORIZED")
                .contains("HttpStatus.FORBIDDEN")
                .contains("HttpStatus.NOT_FOUND")
                .contains("HttpStatus.UNPROCESSABLE_ENTITY")
                .contains("HttpStatus.BAD_GATEWAY")
                .contains("HttpStatus.TOO_MANY_REQUESTS")
                .contains("HttpStatus.INTERNAL_SERVER_ERROR")
                .contains("ErrorCodes.AUTHENTICATION_FAILED")
                .contains("ErrorCodes.INTERNAL_ERROR")
                .doesNotContain("printStackTrace")
                .doesNotContain("getStackTrace()");

        assertThat(standards)
                .contains("### GlobalExceptionHandler SKB v3 coverage (mandatory)")
                .contains("**Update `GlobalExceptionHandler` to handle all SKB v3 exception types.**")
                .contains("security.authentication_failed")
                .contains("validation.failed")
                .contains("security.access_denied")
                .contains("resource.not_found_or_access_denied")
                .contains("business.rule_violation")
                .contains("integration.error")
                .contains("upload.failed")
                .contains("rate_limit.exceeded")
                .contains("internal.error");
    }

    @Test
    void should_keepSkbFifteenFourExceptionListComplete() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);

        // Ordered checklist from SKB §15.4 prose in class javadoc.
        assertThat(handler)
                .contains("validation errors")
                .contains("access denied")
                .contains("authentication failure")
                .contains("not found")
                .contains("business rule exception")
                .contains("integration exception")
                .contains("upload exception")
                .contains("rate limit exception")
                .contains("unexpected exception");
    }
}
