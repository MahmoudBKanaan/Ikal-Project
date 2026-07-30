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
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.context.support.StaticMessageSource;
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
 * API-level tests for English fallback on the standard failure envelope (SKB §15.6).
 *
 * <p><strong>Add API tests for English fallback behavior.</strong>
 *
 * <p>Uses a controlled {@link StaticMessageSource} so Arabic-missing keys are intentional (production
 * bundles aim for AR/EN parity; fallback is the safety net). Wire path:
 * {@code Accept-Language} → {@link GlobalExceptionHandler} → {@link MessageService}.
 *
 * <p>Covers:
 *
 * <ul>
 *   <li>Arabic locale + English-only catalog key → English text in {@code error.message}
 *   <li>Regional {@code ar-SA} same fallback as {@code ar}
 *   <li>Arabic present → Arabic wins (no English override)
 *   <li>Both missing for a key → {@link MessageService} returns the code; localizers may map to
 *       generic catalog text on the API envelope
 *   <li>English locale still resolves English (no Arabic leakage for EN-only keys)
 *   <li>Multiple SKB §15.4 categories through MockMvc
 *   <li>Jackson serialization of fallback text
 * </ul>
 */
@Tag("unit")
class EnglishFallbackApiTest {

    private static final Pattern ARABIC_SCRIPT = Pattern.compile("\\p{IsArabic}");

    private static final String EN_ACCESS_DENIED = "Access denied.";
    private static final String EN_AUTH_FAILED = "Authentication failed.";
    private static final String EN_VALIDATION_FAILED = "Validation failed.";
    private static final String AR_VALIDATION_FAILED = "فشل التحقق من صحة البيانات.";
    private static final String EN_REQUEST_INVALID = "Invalid request.";
    private static final String EN_INTERNAL = "Unexpected server error.";
    private static final String EN_NOT_FOUND = "The resource was not found or you do not have access.";
    private static final String EN_ORDER_NOT_FOUND = "Order was not found or you do not have access.";
    private static final String EN_UPLOAD_FAILED = "File upload failed.";
    private static final String EN_UPLOAD_TOO_LARGE = "The file exceeds the maximum allowed size.";
    private static final String EN_RATE_LIMIT = "Rate limit exceeded. Please try again later.";
    private static final String EN_RATE_LIMIT_OTP = "Too many verification code requests. Please try again later.";
    private static final String EN_INTEGRATION = "An external integration error occurred.";
    private static final String EN_PROVIDER_UNAVAILABLE = "The external provider is temporarily unavailable.";
    private static final String EN_BUSINESS = "The request violates a business rule.";
    private static final String EN_INVALID_TRANSITION = "This status transition is not allowed.";
    private static final String EN_ONLY_PROBE = "English-only probe message for fallback API tests.";
    private static final String MISSING_BOTH_KEY = "test.missing.both.locales";

    private MockMvc mockMvc;
    private MessageService messageService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        this.messageService = new MessageService(fallbackProbeMessageSource());
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.mockMvc = MockMvcBuilders.standaloneSetup(new EnglishFallbackProbeController())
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
    // Add API tests for English fallback behavior — Arabic locale, EN-only keys
    // -------------------------------------------------------------------------

    @Test
    void accessDenied_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        // Add API tests for English fallback behavior.
        performArabicGet("/api/v1/probe/english-fallback/access-denied")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.SECURITY_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.message").value(EN_ACCESS_DENIED))
                // messageAr also resolves via MessageService(AR) → English fallback when AR missing
                .andExpect(jsonPath("$.error.messageAr").value(EN_ACCESS_DENIED))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL));

        assertThat(EN_ACCESS_DENIED).doesNotMatch(ARABIC_SCRIPT);
        assertThat(messageService.getMessage("error.access.denied", Locale.forLanguageTag("ar")))
                .isEqualTo(EN_ACCESS_DENIED);
    }

    @Test
    void authenticationFailed_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/authentication-failed")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.AUTHENTICATION_FAILED))
                .andExpect(jsonPath("$.error.message").value(EN_AUTH_FAILED))
                .andExpect(jsonPath("$.error.messageAr").value(EN_AUTH_FAILED));
    }

    @Test
    void requestInvalid_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/request-invalid")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.REQUEST_INVALID))
                .andExpect(jsonPath("$.error.message").value(EN_REQUEST_INVALID))
                .andExpect(jsonPath("$.error.messageAr").value(EN_REQUEST_INVALID));
    }

    @Test
    void internalError_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/internal")
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.INTERNAL_ERROR))
                .andExpect(jsonPath("$.error.message").value(EN_INTERNAL))
                .andExpect(jsonPath("$.error.messageAr").value(EN_INTERNAL));
    }

    @Test
    void notFoundOrAccessDenied_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/not-found-or-access-denied")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.message").value(EN_NOT_FOUND))
                .andExpect(jsonPath("$.error.messageAr").value(EN_NOT_FOUND));
    }

    @Test
    void orderNotFoundOrAccessDenied_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/not-found-or-access-denied/order")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.NOT_FOUND_OR_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.message").value(EN_ORDER_NOT_FOUND))
                .andExpect(jsonPath("$.error.messageAr").value(EN_ORDER_NOT_FOUND));
    }

    @Test
    void uploadTooLarge_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/upload-too-large")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.UPLOAD_FAILED))
                .andExpect(jsonPath("$.error.message").value(EN_UPLOAD_TOO_LARGE))
                .andExpect(jsonPath("$.error.messageAr").value(EN_UPLOAD_TOO_LARGE));
    }

    @Test
    void rateLimitOtp_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/rate-limit-otp")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.RATE_LIMIT_EXCEEDED))
                .andExpect(jsonPath("$.error.message").value(EN_RATE_LIMIT_OTP))
                .andExpect(jsonPath("$.error.messageAr").value(EN_RATE_LIMIT_OTP));
    }

    @Test
    void integrationProviderUnavailable_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/integration-provider-unavailable")
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.INTEGRATION_ERROR))
                .andExpect(jsonPath("$.error.message").value(EN_PROVIDER_UNAVAILABLE))
                .andExpect(jsonPath("$.error.messageAr").value(EN_PROVIDER_UNAVAILABLE));
    }

    @Test
    void businessRuleInvalidTransition_arabicLocale_fallsBackToEnglishWhenArabicMissing() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/business-invalid-transition")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.BUSINESS_RULE_VIOLATION))
                .andExpect(jsonPath("$.error.message").value(EN_INVALID_TRANSITION))
                .andExpect(jsonPath("$.error.messageAr").value(EN_INVALID_TRANSITION));
    }

    @Test
    void englishOnlyProbeKey_arabicLocale_fallsBackToEnglishOnApiEnvelope() throws Exception {
        performArabicGet("/api/v1/probe/english-fallback/english-only-probe")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.BUSINESS_RULE_VIOLATION))
                .andExpect(jsonPath("$.error.message").value(EN_ONLY_PROBE))
                .andExpect(jsonPath("$.error.messageAr").value(EN_ONLY_PROBE));
    }

    @Test
    void arabicSaudiAcceptLanguage_fallsBackToEnglishWhenArabicMissing() throws Exception {
        mockMvc.perform(get("/api/v1/probe/english-fallback/access-denied")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.message").value(EN_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.messageAr").value(EN_ACCESS_DENIED))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    // -------------------------------------------------------------------------
    // Arabic present → no English override
    // -------------------------------------------------------------------------

    @Test
    void validationFailure_arabicPresent_doesNotOverrideWithEnglish() throws Exception {
        // Add API tests for English fallback behavior — AR wins when present.
        mockMvc.perform(post("/api/v1/probe/english-fallback/validation")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.VALIDATION_FAILED))
                .andExpect(jsonPath("$.error.message").value(AR_VALIDATION_FAILED))
                .andExpect(jsonPath("$.error.messageAr").value(AR_VALIDATION_FAILED))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        assertThat(AR_VALIDATION_FAILED).containsPattern(ARABIC_SCRIPT);
        assertThat(AR_VALIDATION_FAILED).isNotEqualTo(EN_VALIDATION_FAILED);
    }

    @Test
    void validationFailure_englishLocale_returnsEnglishNotArabic() throws Exception {
        mockMvc.perform(post("/api/v1/probe/english-fallback/validation")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.message").value(EN_VALIDATION_FAILED))
                // messageAr always resolved for AR locale; Arabic is present so Arabic is returned
                .andExpect(jsonPath("$.error.messageAr").value(AR_VALIDATION_FAILED));
    }

    // -------------------------------------------------------------------------
    // Both missing → MessageService code; localizer uses generic catalog on API
    // -------------------------------------------------------------------------

    @Test
    void bothLocalesMissing_messageServiceReturnsStableCode() {
        // Add API tests for English fallback behavior — ultimate fallback is the message code.
        assertThat(messageService.getMessage(MISSING_BOTH_KEY, Locale.forLanguageTag("ar")))
                .isEqualTo(MISSING_BOTH_KEY);
        assertThat(messageService.getMessage(MISSING_BOTH_KEY, Locale.ENGLISH)).isEqualTo(MISSING_BOTH_KEY);
    }

    @Test
    void bothLocalesMissing_arabicRequest_localizerFallsBackToGenericEnglishCatalogOnApiEnvelope()
            throws Exception {
        // Domain key absent in both locales → BusinessRuleErrorLocalizer uses generic EN catalog.
        performArabicGet("/api/v1/probe/english-fallback/missing-both")
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.BUSINESS_RULE_VIOLATION))
                .andExpect(jsonPath("$.error.message").value(EN_BUSINESS))
                .andExpect(jsonPath("$.error.messageAr").value(EN_BUSINESS));
    }

    // -------------------------------------------------------------------------
    // English locale + EN-only key
    // -------------------------------------------------------------------------

    @Test
    void englishLocale_englishOnlyKey_returnsEnglishWithoutFallbackSideEffects() throws Exception {
        mockMvc.perform(get("/api/v1/probe/english-fallback/access-denied")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.message").value(EN_ACCESS_DENIED))
                .andExpect(jsonPath("$.error.messageAr").value(EN_ACCESS_DENIED))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    // -------------------------------------------------------------------------
    // MessageService contract used by the API layer + Jackson
    // -------------------------------------------------------------------------

    @Test
    void messageService_fallbackRules_matchSkbForApiLayer() {
        // Add API tests for English fallback behavior — unit contract used by handlers.
        assertThat(MessageService.shouldFallbackToEnglish(Locale.forLanguageTag("ar"))).isTrue();
        assertThat(MessageService.shouldFallbackToEnglish(Locale.forLanguageTag("ar-SA"))).isTrue();
        assertThat(MessageService.shouldFallbackToEnglish(Locale.ENGLISH)).isFalse();

        assertThat(messageService.getMessage("error.access.denied", Locale.forLanguageTag("ar")))
                .isEqualTo(EN_ACCESS_DENIED);
        assertThat(messageService.getMessage("error.validation.failed", Locale.forLanguageTag("ar")))
                .isEqualTo(AR_VALIDATION_FAILED);
        assertThat(messageService.getMessage(MISSING_BOTH_KEY, Locale.forLanguageTag("ar")))
                .isEqualTo(MISSING_BOTH_KEY);
        assertThat(messageService.getMessage("english.only.probe", "ar")).isEqualTo(EN_ONLY_PROBE);
    }

    @Test
    void jacksonSerializesEnglishFallbackTextOnFailureEnvelope() throws Exception {
        UUID requestId = UUID.randomUUID();
        ApiError error = new ApiError(
                ErrorCodes.SECURITY_ACCESS_DENIED,
                EN_ACCESS_DENIED,
                EN_ACCESS_DENIED,
                List.of());

        String json = objectMapper.writeValueAsString(ApiResponse.failure(error, requestId, "ar"));
        JsonNode node = objectMapper.readTree(json);

        assertThat(node.path("success").asBoolean()).isFalse();
        assertThat(node.path("error").path("message").asText()).isEqualTo(EN_ACCESS_DENIED);
        assertThat(node.path("error").path("messageAr").asText()).isEqualTo(EN_ACCESS_DENIED);
        assertThat(node.path("meta").path("direction").asText()).isEqualTo("RTL");
        assertThat(node.path("error").path("message").asText()).doesNotMatch(ARABIC_SCRIPT);
    }

    @Test
    void arabicErrorResponses_doNotEchoRawExceptionEnglishWhenCatalogFallbackApplies() throws Exception {
        String body = mockMvc.perform(get("/api/v1/probe/english-fallback/authentication-failed")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnauthorized())
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains(EN_AUTH_FAILED)
                .doesNotContain("Bad credentials")
                .doesNotContain("secret@example.com");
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

    /**
     * Controlled catalog: most keys English-only (to force fallback); validation has both locales
     * (to prove Arabic is not overridden); one key missing entirely.
     */
    private static StaticMessageSource fallbackProbeMessageSource() {
        StaticMessageSource source = new StaticMessageSource();
        Locale ar = Locale.forLanguageTag("ar");

        // EN-only standard keys (fallback proof)
        source.addMessage("error.access.denied", Locale.ENGLISH, EN_ACCESS_DENIED);
        source.addMessage("error.security.authentication_failed", Locale.ENGLISH, EN_AUTH_FAILED);
        source.addMessage("error.request.invalid", Locale.ENGLISH, EN_REQUEST_INVALID);
        source.addMessage("error.internal", Locale.ENGLISH, EN_INTERNAL);
        source.addMessage("error.not_found_or_access_denied", Locale.ENGLISH, EN_NOT_FOUND);
        source.addMessage("order.not_found_or_access_denied", Locale.ENGLISH, EN_ORDER_NOT_FOUND);
        source.addMessage("error.upload.failed", Locale.ENGLISH, EN_UPLOAD_FAILED);
        source.addMessage(MessageCatalog.UPLOAD_FILE_TOO_LARGE, Locale.ENGLISH, EN_UPLOAD_TOO_LARGE);
        source.addMessage("error.rate_limit.exceeded", Locale.ENGLISH, EN_RATE_LIMIT);
        source.addMessage(MessageCatalog.RATE_LIMIT_OTP, Locale.ENGLISH, EN_RATE_LIMIT_OTP);
        source.addMessage("error.integration.error", Locale.ENGLISH, EN_INTEGRATION);
        source.addMessage(MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE, Locale.ENGLISH, EN_PROVIDER_UNAVAILABLE);
        source.addMessage("error.business.rule_violation", Locale.ENGLISH, EN_BUSINESS);
        source.addMessage(MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION, Locale.ENGLISH, EN_INVALID_TRANSITION);
        source.addMessage("english.only.probe", Locale.ENGLISH, EN_ONLY_PROBE);

        // Both locales present — must not fall back when AR exists
        source.addMessage("error.validation.failed", Locale.ENGLISH, EN_VALIDATION_FAILED);
        source.addMessage("error.validation.failed", ar, AR_VALIDATION_FAILED);

        // MISSING_BOTH_KEY intentionally not registered
        return source;
    }

    @RestController
    static class EnglishFallbackProbeController {

        @PostMapping("/api/v1/probe/english-fallback/validation")
        ApiResponse<ProbeRequest> validation(@Valid @RequestBody ProbeRequest request) {
            return ApiResponse.success(request);
        }

        @GetMapping("/api/v1/probe/english-fallback/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("Missing permission security.user.manage");
        }

        @GetMapping("/api/v1/probe/english-fallback/authentication-failed")
        void authenticationFailed() {
            throw new BadCredentialsException("Bad credentials for user secret@example.com");
        }

        @GetMapping("/api/v1/probe/english-fallback/request-invalid")
        void requestInvalid() {
            throw new IllegalArgumentException("Invalid status FOO for client debug");
        }

        @GetMapping("/api/v1/probe/english-fallback/internal")
        void internal() {
            throw new IllegalStateException("database password leaked for client debug");
        }

        @GetMapping("/api/v1/probe/english-fallback/not-found-or-access-denied")
        void notFoundOrAccessDenied() {
            throw NotFoundOrAccessDeniedException.generic();
        }

        @GetMapping("/api/v1/probe/english-fallback/not-found-or-access-denied/order")
        void notFoundOrAccessDeniedOrder() {
            throw NotFoundOrAccessDeniedException.forResource("order");
        }

        @GetMapping("/api/v1/probe/english-fallback/upload-too-large")
        void uploadTooLarge() {
            throw UploadException.tooLarge();
        }

        @GetMapping("/api/v1/probe/english-fallback/rate-limit-otp")
        void rateLimitOtp() {
            throw RateLimitException.otp();
        }

        @GetMapping("/api/v1/probe/english-fallback/integration-provider-unavailable")
        void integrationProviderUnavailable() {
            throw IntegrationException.providerUnavailable();
        }

        @GetMapping("/api/v1/probe/english-fallback/business-invalid-transition")
        void businessInvalidTransition() {
            throw BusinessRuleException.invalidTransition();
        }

        @GetMapping("/api/v1/probe/english-fallback/english-only-probe")
        void englishOnlyProbe() {
            throw BusinessRuleException.forMessageKey("english.only.probe");
        }

        @GetMapping("/api/v1/probe/english-fallback/missing-both")
        void missingBoth() {
            throw BusinessRuleException.forMessageKey(MISSING_BOTH_KEY);
        }
    }

    public record ProbeRequest(@NotBlank String name) {
    }
}
