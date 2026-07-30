package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes;
import com.ikal.ops.common.exception.BusinessRuleErrorLocalizer;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;

/**
 * Guards SKB rule: Add {@code BusinessRuleException}.
 *
 * <p>SKB §13 / §15.4 — domain business-rule failures use a dedicated exception and locale-aware
 * mapping.
 */
@Tag("unit")
class BusinessRuleExceptionArchitectureTest {

    private static final Path HANDLER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "GlobalExceptionHandler.java");
    private static final Path EXCEPTION = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "BusinessRuleException.java");
    private static final Path LOCALIZER = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "common", "exception", "BusinessRuleErrorLocalizer.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");

    @Test
    void should_documentBusinessRuleException() throws IOException {
        String handler = Files.readString(HANDLER, StandardCharsets.UTF_8);
        String exception = Files.readString(EXCEPTION, StandardCharsets.UTF_8);
        String localizer = Files.readString(LOCALIZER, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);

        assertThat(handler)
                .contains("BusinessRuleException")
                .contains("BusinessRuleErrorLocalizer")
                .contains("HttpStatus.UNPROCESSABLE_ENTITY");

        assertThat(exception)
                .contains("Add {@code BusinessRuleException}")
                .contains("BusinessRuleViolation")
                .contains("invalidTransition")
                .contains("forMessageKey")
                .contains("generic");

        assertThat(localizer)
                .contains("BusinessRuleException")
                .contains("toApiError")
                .contains("MessageService");

        assertThat(standards)
                .contains("### BusinessRuleException (mandatory)")
                .contains("**Add `BusinessRuleException`.**")
                .contains("business.rule_violation");
    }

    @Test
    void should_mapBusinessRuleExceptionToStableCode() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage(
                "error.business.rule_violation", Locale.ENGLISH, "The request violates a business rule.");
        source.addMessage(
                MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION,
                Locale.ENGLISH,
                "This status transition is not allowed.");
        BusinessRuleErrorLocalizer localizer = new BusinessRuleErrorLocalizer(new MessageService(source));

        assertThat(localizer.toApiError(BusinessRuleException.invalidTransition(), Locale.ENGLISH).code())
                .isEqualTo(ErrorCodes.BUSINESS_RULE_VIOLATION);
        assertThat(BusinessRuleException.invalidTransition().resolvedMessageKey())
                .isEqualTo(MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION);
    }
}
