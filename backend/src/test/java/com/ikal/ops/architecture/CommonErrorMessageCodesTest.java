package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.api.ErrorCodes.Category;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add error message codes for all common error categories.
 *
 * <p>SKB §9.5 / §15.4 — consistent error codes for validation, auth, not-found, business rule,
 * integration, upload, rate limit, and internal errors.
 */
@Tag("unit")
class CommonErrorMessageCodesTest {

    private static final Path ERROR_CODES = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "api", "ErrorCodes.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path MESSAGES_EN = Path.of("src", "main", "resources", "i18n", "messages_en.properties");
    private static final Path MESSAGES_AR = Path.of("src", "main", "resources", "i18n", "messages_ar.properties");

    @Test
    void should_documentCommonErrorMessageCodes() throws IOException {
        String errorCodes = Files.readString(ERROR_CODES, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String en = Files.readString(MESSAGES_EN, StandardCharsets.UTF_8);
        String ar = Files.readString(MESSAGES_AR, StandardCharsets.UTF_8);

        assertThat(errorCodes)
                .contains("Add error message codes for all common error categories")
                .contains("AUTHENTICATION_FAILED")
                .contains("BUSINESS_RULE_VIOLATION")
                .contains("INTEGRATION_ERROR")
                .contains("UPLOAD_FAILED")
                .contains("RATE_LIMIT_EXCEEDED")
                .contains("enum Category");

        assertThat(standards)
                .contains("### Error message codes for common error categories (mandatory)")
                .contains("**Add error message codes for all common error categories.**")
                .contains("validation.failed")
                .contains("security.authentication_failed")
                .contains("business.rule_violation")
                .contains("rate_limit.exceeded");

        assertThat(en).contains("error.security.authentication_failed=");
        assertThat(ar).contains("error.security.authentication_failed=");
        assertThat(en).contains("error.rate_limit.exceeded=");
        assertThat(ar).contains("error.rate_limit.exceeded=");
    }

    @Test
    void should_registerCodesForEveryCommonCategory() {
        for (Category category : Category.values()) {
            assertThat(ErrorCodes.codesForCategory(category)).isNotEmpty();
        }
        assertThat(ErrorCodes.standardCodes()).hasSizeGreaterThanOrEqualTo(12);
        assertThat(ErrorCodes.isStandardCode(ErrorCodes.BUSINESS_RULE_VIOLATION)).isTrue();
    }
}
