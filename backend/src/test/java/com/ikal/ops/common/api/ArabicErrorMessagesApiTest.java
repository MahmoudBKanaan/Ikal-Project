package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.exception.AccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.BusinessRuleErrorLocalizer;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.GlobalExceptionHandler;
import com.ikal.ops.common.exception.IntegrationErrorLocalizer;
import com.ikal.ops.common.exception.IntegrationException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.RateLimitErrorLocalizer;
import com.ikal.ops.common.exception.RateLimitException;
import com.ikal.ops.common.exception.UploadErrorLocalizer;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.common.exception.ValidationErrorLocalizer;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * API-level tests for Arabic error messages on the standard failure envelope (SKB §8.1, §8.4,
 * §15.2, §15.6).
 *
 * <p><strong>Add API tests for Arabic error messages.</strong>
 *
 * <p>Uses the real {@code i18n/messages_ar.properties} / {@code messages_en.properties} catalog via
 * {@link ResourceBundleMessageSource} so wire assertions match production message text.
 *
 * <p>Covers:
 *
 * <ul>
 *   <li>{@code Accept-Language: ar} → {@code error.message} is Arabic catalog text
 *   <li>{@code error.messageAr} is always Arabic catalog text (including English locale requests)
 *   <li>Arabic script present on both fields under Arabic locale
 *   <li>SKB §15.4 exception categories that surface client error text
 *   <li>Jackson / JSON path wire format for {@code error.message} / {@code error.messageAr}
 *   <li>{@code meta.locale} / {@code meta.direction} aligned with Arabic errors
 * </ul>
 */
@Tag("unit")
class ArabicErrorMessagesApiTest {

    /** Matches at least one Arabic letter (Unicode Arabic blocks). */
    private static final Pattern ARABIC_SCRIPT = Pattern.compile("\\p{IsArabic}");

    private MockMvc mockMvc;
    private MessageService messageService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        this.messageService = new MessageService(applicationMessageSource());
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.mockMvc = MockMvcBuilders.standaloneSetup(new ArabicErrorProbeController())
                .addFilters(new RequestContextFilter())
                .setControllerAdvice(new GlobalExceptionHandler(
                        new ValidationErrorLocalizer(messageService),
                        new AccessDeniedErrorLocalizer(messageService),
                        new NotFoundOrAccessDeniedErrorLocalizer(messageService),
                        new UploadErrorLocalizer(messageService),
                        new RateLimitErrorLocalizer(messageService),
                        new IntegrationErrorLocalizer(messageService),
                        new BusinessRuleErrorLocalizer(messageService),
                        messageService))
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    // -------------------------------------------------------------------------
    // Add API tests for Arabic error messages — Accept-Language: ar
    // -------------------------------------------------------------------------

    @Test
    void validationFailure_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        // Add API tests for Arabic error messages.
        String expectedAr = catalogAr("error.validation.failed");

        mockMvc.perform(post("/api/v1/probe/arabic-errors/validation")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.VALIDATION_FAILED))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL));

        assertArabicScript(expectedAr);
    }

    @Test
    void accessDenied_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        String expectedAr = catalogAr("error.access.denied");

        performArabicGet("/api/v1/probe/arabic-errors/access-denied")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.SECURITY_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        assertArabicScript(expectedAr);
    }

    @Test
    void authenticationFailed_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        String expectedAr = catalogAr("error.security.authentication_failed");

        performArabicGet("/api/v1/probe/arabic-errors/authentication-failed")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.AUTHENTICATION_FAILED))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void notFoundOrAccessDenied_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        String expectedAr = catalogAr("order.not_found_or_access_denied");

        performArabicGet("/api/v1/probe/arabic-errors/not-found-or-access-denied/order")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void uploadTooLarge_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        String expectedAr = catalogAr(MessageCatalog.UPLOAD_FILE_TOO_LARGE);

        performArabicGet("/api/v1/probe/arabic-errors/upload-too-large")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.UPLOAD_FAILED))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void rateLimitOtp_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        String expectedAr = catalogAr(MessageCatalog.RATE_LIMIT_OTP);

        performArabicGet("/api/v1/probe/arabic-errors/rate-limit-otp")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.RATE_LIMIT_EXCEEDED))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void integrationProviderUnavailable_arabicAcceptLanguage_returnsArabicMessageAndMessageAr()
            throws Exception {
        String expectedAr = catalogAr(MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE);

        performArabicGet("/api/v1/probe/arabic-errors/integration-provider-unavailable")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.INTEGRATION_ERROR))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void businessRuleInvalidTransition_arabicAcceptLanguage_returnsArabicMessageAndMessageAr()
            throws Exception {
        String expectedAr = catalogAr(MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION);

        performArabicGet("/api/v1/probe/arabic-errors/business-invalid-transition")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.BUSINESS_RULE_VIOLATION))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void requestInvalid_arabicAcceptLanguage_returnsArabicMessageAndMessageAr() throws Exception {
        String expectedAr = catalogAr("error.request.invalid");

        performArabicGet("/api/v1/probe/arabic-errors/request-invalid")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.REQUEST_INVALID))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));

        assertArabicScript(expectedAr);
    }

    @Test
    void internalError_arabicAcceptLanguage_returnsSafeArabicCatalogMessage() throws Exception {
        String expectedAr = catalogAr("error.internal");

        performArabicGet("/api/v1/probe/arabic-errors/internal")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.INTERNAL_ERROR))
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        assertArabicScript(expectedAr);
    }

    @Test
    void arabicSaudiAcceptLanguage_returnsArabicErrorMessages() throws Exception {
        String expectedAr = catalogAr("error.access.denied");

        mockMvc.perform(get("/api/v1/probe/arabic-errors/access-denied")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.message").value(expectedAr))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    // -------------------------------------------------------------------------
    // messageAr always Arabic — including English Accept-Language
    // -------------------------------------------------------------------------

    @Test
    void englishAcceptLanguage_stillPopulatesMessageArWithArabicCatalogText() throws Exception {
        // Add API tests for Arabic error messages — messageAr is always Arabic.
        String expectedAr = catalogAr("error.access.denied");
        String expectedEn = catalogEn("error.access.denied");

        mockMvc.perform(get("/api/v1/probe/arabic-errors/access-denied")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.message").value(expectedEn))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));

        assertArabicScript(expectedAr);
        assertThat(expectedEn).doesNotMatch(ARABIC_SCRIPT);
        assertThat(expectedAr).isNotEqualTo(expectedEn);
    }

    @Test
    void englishAcceptLanguage_validationStillPopulatesMessageAr() throws Exception {
        String expectedAr = catalogAr("error.validation.failed");
        String expectedEn = catalogEn("error.validation.failed");

        mockMvc.perform(post("/api/v1/probe/arabic-errors/validation")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(expectedEn))
                .andExpect(jsonPath("$.error.messageAr").value(expectedAr));
    }

    // -------------------------------------------------------------------------
    // Wire-format / Jackson
    // -------------------------------------------------------------------------

    @Test
    void jacksonSerializesMessageArOnFailureEnvelope() throws Exception {
        UUID requestId = UUID.randomUUID();
        String messageAr = catalogAr("error.validation.failed");
        ApiError error = new ApiError(
                ErrorCodes.VALIDATION_FAILED,
                messageAr,
                messageAr,
                List.of());

        String json = objectMapper.writeValueAsString(ApiResponse.failure(error, requestId, "ar"));
        JsonNode node = objectMapper.readTree(json);

        assertThat(node.path("success").asBoolean()).isFalse();
        assertThat(node.path("error").path("message").asText()).isEqualTo(messageAr);
        assertThat(node.path("error").path("messageAr").asText()).isEqualTo(messageAr);
        assertThat(node.path("error").path("messageAr").asText()).containsPattern(ARABIC_SCRIPT);
        assertThat(node.path("meta").path("direction").asText()).isEqualTo("RTL");
    }

    @Test
    void allStandardErrorCodeCatalogKeys_haveNonBlankArabicMessages() {
        // Add API tests for Arabic error messages — catalog completeness for wire paths.
        for (String code : ErrorCodes.standardCodes()) {
            String key = ErrorCodes.messageKey(code);
            String ar = messageService.getMessage(key, Locale.forLanguageTag("ar"));
            assertThat(ar)
                    .as("Arabic catalog text for %s (%s)", code, key)
                    .isNotBlank()
                    .isNotEqualTo(key);
            assertThat(ar)
                    .as("Arabic catalog text for %s should contain Arabic script", code)
                    .containsPattern(ARABIC_SCRIPT);
        }
    }

    @Test
    void arabicErrorMessages_doNotLeakEnglishExceptionTextOnArabicLocale() throws Exception {
        String body = mockMvc.perform(get("/api/v1/probe/arabic-errors/authentication-failed")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8);

        assertThat(body)
                .doesNotContain("Bad credentials")
                .doesNotContain("secret@example.com")
                .contains(catalogAr("error.security.authentication_failed"));
    }

    // -------------------------------------------------------------------------
    // helpers
    // -------------------------------------------------------------------------

    private ResultActions performArabicGet(String path) throws Exception {
        UUID requestId = UUID.randomUUID();
        return mockMvc.perform(get(path)
                .header(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString())
                .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                .accept(MediaType.APPLICATION_JSON));
    }

    private String catalogAr(String messageKey) {
        return messageService.getMessage(messageKey, Locale.forLanguageTag("ar"));
    }

    private String catalogEn(String messageKey) {
        return messageService.getMessage(messageKey, Locale.ENGLISH);
    }

    private static void assertArabicScript(String text) {
        assertThat(text).isNotBlank().containsPattern(ARABIC_SCRIPT);
    }

    private static ResourceBundleMessageSource applicationMessageSource() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename(MessageCatalog.SPRING_BASENAME);
        messageSource.setDefaultEncoding(StandardCharsets.UTF_8.name());
        messageSource.setUseCodeAsDefaultMessage(true);
        return messageSource;
    }

    /**
     * Probe endpoints that throw SKB §15.4 exception types so the handler produces real error
     * envelopes.
     */
    @RestController
    static class ArabicErrorProbeController {

        @PostMapping("/api/v1/probe/arabic-errors/validation")
        ApiResponse<ProbeRequest> validation(@Valid @RequestBody ProbeRequest request) {
            return ApiResponse.success(request);
        }

        @GetMapping("/api/v1/probe/arabic-errors/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("Missing permission security.user.manage");
        }

        @GetMapping("/api/v1/probe/arabic-errors/authentication-failed")
        void authenticationFailed() {
            throw new BadCredentialsException("Bad credentials for user secret@example.com");
        }

        @GetMapping("/api/v1/probe/arabic-errors/not-found-or-access-denied/order")
        void notFoundOrAccessDeniedOrder() {
            throw NotFoundOrAccessDeniedException.forResource("order");
        }

        @GetMapping("/api/v1/probe/arabic-errors/upload-too-large")
        void uploadTooLarge() {
            throw UploadException.tooLarge();
        }

        @GetMapping("/api/v1/probe/arabic-errors/rate-limit-otp")
        void rateLimitOtp() {
            throw RateLimitException.otp();
        }

        @GetMapping("/api/v1/probe/arabic-errors/integration-provider-unavailable")
        void integrationProviderUnavailable() {
            throw IntegrationException.providerUnavailable();
        }

        @GetMapping("/api/v1/probe/arabic-errors/business-invalid-transition")
        void businessInvalidTransition() {
            throw BusinessRuleException.invalidTransition();
        }

        @GetMapping("/api/v1/probe/arabic-errors/request-invalid")
        void requestInvalid() {
            throw new IllegalArgumentException("Invalid status FOO for client debug");
        }

        @GetMapping("/api/v1/probe/arabic-errors/internal")
        void internal() {
            throw new IllegalStateException("database password leaked for client debug");
        }
    }

    public record ProbeRequest(@NotBlank String name) {
    }
}
