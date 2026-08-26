package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ErrorCodes.Category;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.core.io.ClassPathResource;

/**
 * Unit tests for common API error message codes (SKB §9.5 / §15.4).
 *
 * <p><strong>Add error message codes for all common error categories.</strong>
 */
@Tag("unit")
class ErrorCodesTest {

    private static final Pattern ERROR_CODE_PATTERN = Pattern.compile("[a-z][a-z0-9_]*(\\.[a-z][a-z0-9_]*)+");

    @Test
    void exposesKnowledgeBaseStandardErrorCodes() {
        assertThat(ErrorCodes.standardCodes())
                .containsExactlyInAnyOrder(
                        ErrorCodes.VALIDATION_FAILED,
                        ErrorCodes.REQUEST_INVALID,
                        ErrorCodes.REQUEST_BODY_TOO_LARGE,
                        ErrorCodes.AUTHENTICATION_FAILED,
                        ErrorCodes.CUSTOMER_LOGIN_EMAIL_NOT_REGISTERED,
                        ErrorCodes.CUSTOMER_LOGIN_USERNAME_NOT_REGISTERED,
                        ErrorCodes.CUSTOMER_LOGIN_MOBILE_NOT_REGISTERED,
                        ErrorCodes.CUSTOMER_LOGIN_WRONG_PASSWORD,
                        ErrorCodes.PASSWORD_RESET_INVALID,
                        ErrorCodes.PASSWORD_RESET_USED,
                        ErrorCodes.SECURITY_ACCESS_DENIED,
                        ErrorCodes.RESOURCE_NOT_FOUND,
                        ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED,
                        ErrorCodes.RESOURCE_CONFLICT,
                        ErrorCodes.BUSINESS_RULE_VIOLATION,
                        ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE,
                        ErrorCodes.INTEGRATION_ERROR,
                        ErrorCodes.UPLOAD_FAILED,
                        ErrorCodes.RATE_LIMIT_EXCEEDED,
                        ErrorCodes.INTERNAL_ERROR);
    }

    @Test
    void coversAllCommonSkbCategories() {
        assertThat(ErrorCodes.allCategories())
                .containsExactlyInAnyOrder(
                        Category.VALIDATION,
                        Category.REQUEST,
                        Category.AUTHENTICATION,
                        Category.AUTHORIZATION,
                        Category.NOT_FOUND,
                        Category.CONFLICT,
                        Category.BUSINESS_RULE,
                        Category.INTEGRATION,
                        Category.UPLOAD,
                        Category.RATE_LIMIT,
                        Category.INTERNAL);

        for (Category category : Category.values()) {
            assertThat(ErrorCodes.codesForCategory(category))
                    .as("category %s must have at least one code", category)
                    .isNotEmpty();
        }
    }

    @Test
    void standardErrorCodesUseStableDotSeparatedApiFormat() {
        assertThat(ErrorCodes.standardCodes())
                .allSatisfy(code -> assertThat(code).matches(ERROR_CODE_PATTERN));
    }

    @Test
    void standardErrorCodesMapToMessageBundleKeys() {
        assertThat(ErrorCodes.messageKey(ErrorCodes.VALIDATION_FAILED)).isEqualTo("error.validation.failed");
        assertThat(ErrorCodes.messageKey(ErrorCodes.REQUEST_INVALID)).isEqualTo("error.request.invalid");
        assertThat(ErrorCodes.messageKey(ErrorCodes.REQUEST_BODY_TOO_LARGE))
                .isEqualTo("error.request.body_too_large");
        assertThat(ErrorCodes.messageKey(ErrorCodes.AUTHENTICATION_FAILED))
                .isEqualTo("error.security.authentication_failed");
        assertThat(ErrorCodes.messageKey(ErrorCodes.SECURITY_ACCESS_DENIED)).isEqualTo("error.access.denied");
        assertThat(ErrorCodes.messageKey(ErrorCodes.RESOURCE_NOT_FOUND)).isEqualTo("error.resource.not_found");
        assertThat(ErrorCodes.messageKey(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED))
                .isEqualTo("error.not_found_or_access_denied");
        assertThat(ErrorCodes.messageKey(ErrorCodes.RESOURCE_CONFLICT)).isEqualTo("error.resource.conflict");
        assertThat(ErrorCodes.messageKey(ErrorCodes.BUSINESS_RULE_VIOLATION))
                .isEqualTo("error.business.rule_violation");
        assertThat(ErrorCodes.messageKey(ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE))
                .isEqualTo("business.delivery.not_available");
        assertThat(ErrorCodes.messageKey(ErrorCodes.INTEGRATION_ERROR)).isEqualTo("error.integration.error");
        assertThat(ErrorCodes.messageKey(ErrorCodes.UPLOAD_FAILED)).isEqualTo("error.upload.failed");
        assertThat(ErrorCodes.messageKey(ErrorCodes.RATE_LIMIT_EXCEEDED)).isEqualTo("error.rate_limit.exceeded");
        assertThat(ErrorCodes.messageKey(ErrorCodes.INTERNAL_ERROR)).isEqualTo("error.internal");
    }

    @Test
    void unknownErrorCodeMapsToItself() {
        assertThat(ErrorCodes.messageKey("custom.module_error")).isEqualTo("custom.module_error");
        assertThat(ErrorCodes.isStandardCode("custom.module_error")).isFalse();
        assertThat(ErrorCodes.isStandardCode(ErrorCodes.VALIDATION_FAILED)).isTrue();
    }

    @Test
    void categoriesAndSuggestedHttpStatusAlignWithSkbHandlers() {
        assertThat(ErrorCodes.category(ErrorCodes.VALIDATION_FAILED)).contains(Category.VALIDATION);
        assertThat(ErrorCodes.category(ErrorCodes.AUTHENTICATION_FAILED)).contains(Category.AUTHENTICATION);
        assertThat(ErrorCodes.category(ErrorCodes.SECURITY_ACCESS_DENIED)).contains(Category.AUTHORIZATION);
        assertThat(ErrorCodes.category(ErrorCodes.BUSINESS_RULE_VIOLATION)).contains(Category.BUSINESS_RULE);
        assertThat(ErrorCodes.category(ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE))
                .contains(Category.BUSINESS_RULE);
        assertThat(ErrorCodes.category(ErrorCodes.INTEGRATION_ERROR)).contains(Category.INTEGRATION);
        assertThat(ErrorCodes.category(ErrorCodes.UPLOAD_FAILED)).contains(Category.UPLOAD);
        assertThat(ErrorCodes.category(ErrorCodes.RATE_LIMIT_EXCEEDED)).contains(Category.RATE_LIMIT);
        assertThat(ErrorCodes.category(ErrorCodes.INTERNAL_ERROR)).contains(Category.INTERNAL);

        assertThat(ErrorCodes.suggestedHttpStatus(ErrorCodes.AUTHENTICATION_FAILED)).contains(401);
        assertThat(ErrorCodes.suggestedHttpStatus(ErrorCodes.SECURITY_ACCESS_DENIED)).contains(403);
        assertThat(ErrorCodes.suggestedHttpStatus(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED)).contains(404);
        assertThat(ErrorCodes.suggestedHttpStatus(ErrorCodes.DELIVERY_ADDRESS_OUTSIDE_SERVICE_ZONE))
                .contains(422);
        assertThat(ErrorCodes.suggestedHttpStatus(ErrorCodes.RATE_LIMIT_EXCEEDED)).contains(429);
        assertThat(ErrorCodes.suggestedHttpStatus(ErrorCodes.INTERNAL_ERROR)).contains(500);
    }

    @Test
    void everyStandardErrorCodeHasEnglishAndArabicBundleMessages() {
        MessageServiceProbe messageService = new MessageServiceProbe();

        assertThat(ErrorCodes.standardCodes())
                .allSatisfy(code -> {
                    String messageKey = ErrorCodes.messageKey(code);
                    assertThat(messageService.getMessage(messageKey, Locale.ENGLISH)).isNotEqualTo(messageKey);
                    assertThat(messageService.getMessage(messageKey, Locale.forLanguageTag("ar")))
                            .isNotEqualTo(messageKey);
                });
    }

    @Test
    void bundleFilesContainAllStandardMessageKeys() throws IOException {
        Properties english = loadProperties("i18n/messages_en.properties");
        Properties arabic = loadProperties("i18n/messages_ar.properties");

        assertThat(ErrorCodes.standardCodes())
                .map(ErrorCodes::messageKey)
                .allSatisfy(messageKey -> {
                    assertThat(english).containsKey(messageKey);
                    assertThat(arabic).containsKey(messageKey);
                });
    }

    private Properties loadProperties(String path) throws IOException {
        Properties properties = new Properties();
        ClassPathResource resource = new ClassPathResource(path);
        try (InputStreamReader reader = new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private static final class MessageServiceProbe {
        private final ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();

        private MessageServiceProbe() {
            messageSource.setBasename("i18n/messages");
            messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
            messageSource.setUseCodeAsDefaultMessage(true);
        }

        private String getMessage(String code, Locale locale) {
            return messageSource.getMessage(code, null, code, locale);
        }
    }
}
