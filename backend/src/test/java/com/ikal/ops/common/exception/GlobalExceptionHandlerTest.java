package com.ikal.ops.common.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.i18n.MessageCatalog;
import com.ikal.ops.common.i18n.MessageService;
import com.ikal.ops.security.exception.CustomerLoginException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import jakarta.persistence.PersistenceException;
import java.sql.SQLException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Exception handler tests for all SKB §15.4 exception types.
 *
 * <p><strong>Update {@code GlobalExceptionHandler} to handle all SKB v3 exception types.</strong>
 */
@Tag("unit")
class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        MessageService messageService = messageService();
        this.mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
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

    @Test
    void validationFailuresReturnLocalizedArabicEnvelopeWithFieldErrors() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(post("/test/validation")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("validation.failed"))
                .andExpect(jsonPath("$.error.message").value("فشل التحقق من صحة البيانات."))
                .andExpect(jsonPath("$.error.messageAr").value("فشل التحقق من صحة البيانات."))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.error.fieldErrors[0].code").value("NotBlank"))
                .andExpect(jsonPath("$.error.fieldErrors[0].message").value("يجب ألا يكون فارغاً"))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void carrierUniquenessConflictReturnsSpecificSafeFieldError() throws Exception {
        mockMvc.perform(get("/test/data-integrity/carrier-whatsapp")
                        .header("Accept-Language", "en"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("business.rule_violation"))
                .andExpect(jsonPath("$.error.message")
                        .value("A carrier with this WhatsApp number already exists."))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("whatsappNumber"))
                .andExpect(jsonPath("$.error.fieldErrors[0].code").value("AlreadyUsed"));
    }

    @Test
    void validationFailuresReturnLocalizedEnglishEnvelope() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(post("/test/validation")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "en")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("validation.failed"))
                .andExpect(jsonPath("$.error.message").value("Validation failed."))
                .andExpect(jsonPath("$.error.messageAr").value("فشل التحقق من صحة البيانات."))
                .andExpect(jsonPath("$.error.fieldErrors[0].message").value("must not be blank"))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void accessDeniedFailuresReturnLocalizedArabicEnvelope() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/access-denied")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("security.access_denied"))
                .andExpect(jsonPath("$.error.message").value("تم رفض الوصول."))
                .andExpect(jsonPath("$.error.messageAr").value("تم رفض الوصول."))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void accessDeniedFailuresReturnLocalizedEnglishEnvelope() throws Exception {
        mockMvc.perform(get("/test/access-denied").header("Accept-Language", "en"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("security.access_denied"))
                .andExpect(jsonPath("$.error.message").value("Access denied."))
                .andExpect(jsonPath("$.error.messageAr").value("تم رفض الوصول."))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void notFoundOrAccessDeniedReturnsLocalizedArabicEnvelopeForOrder() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/not-found-or-access-denied/order")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("resource.not_found_or_access_denied"))
                .andExpect(jsonPath("$.error.message").value("لم يتم العثور على الطلب أو لا تملك صلاحية الوصول."))
                .andExpect(jsonPath("$.error.messageAr").value("لم يتم العثور على الطلب أو لا تملك صلاحية الوصول."))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void notFoundOrAccessDeniedReturnsLocalizedEnglishGenericEnvelope() throws Exception {
        mockMvc.perform(get("/test/not-found-or-access-denied")
                        .header("Accept-Language", "en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("resource.not_found_or_access_denied"))
                .andExpect(jsonPath("$.error.message")
                        .value("The resource was not found or you do not have access."))
                .andExpect(jsonPath("$.error.messageAr")
                        .value("لم يتم العثور على المورد أو لا تملك صلاحية الوصول."))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void uploadFailuresReturnLocalizedArabicEnvelopeForTooLarge() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/upload-failed/too-large")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("upload.failed"))
                .andExpect(jsonPath("$.error.message").value("يتجاوز الملف الحد الأقصى المسموح للحجم."))
                .andExpect(jsonPath("$.error.messageAr").value("يتجاوز الملف الحد الأقصى المسموح للحجم."))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void uploadFailuresReturnLocalizedEnglishGenericEnvelope() throws Exception {
        mockMvc.perform(get("/test/upload-failed").header("Accept-Language", "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("upload.failed"))
                .andExpect(jsonPath("$.error.message").value("File upload failed."))
                .andExpect(jsonPath("$.error.messageAr").value("فشل رفع الملف."))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void rateLimitFailuresReturnLocalizedArabicEnvelopeForOtp() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/rate-limit/otp")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("rate_limit.exceeded"))
                .andExpect(jsonPath("$.error.message").value("طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً."))
                .andExpect(jsonPath("$.error.messageAr").value("طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً."))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void rateLimitFailuresReturnLocalizedEnglishGenericEnvelope() throws Exception {
        mockMvc.perform(get("/test/rate-limit").header("Accept-Language", "en"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.error.code").value("rate_limit.exceeded"))
                .andExpect(jsonPath("$.error.message").value("Rate limit exceeded. Please try again later."))
                .andExpect(jsonPath("$.error.messageAr").value("تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً."))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void integrationFailuresReturnLocalizedArabicEnvelopeForProviderUnavailable() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/integration-error/provider-unavailable")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("integration.error"))
                .andExpect(jsonPath("$.error.message").value("مزود الخدمة الخارجي غير متاح مؤقتاً."))
                .andExpect(jsonPath("$.error.messageAr").value("مزود الخدمة الخارجي غير متاح مؤقتاً."))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void integrationFailuresReturnLocalizedEnglishGenericEnvelope() throws Exception {
        mockMvc.perform(get("/test/integration-error").header("Accept-Language", "en"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value("integration.error"))
                .andExpect(jsonPath("$.error.message").value("An external integration error occurred."))
                .andExpect(jsonPath("$.error.messageAr").value("حدث خطأ في التكامل الخارجي."))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void businessRuleFailuresReturnLocalizedArabicEnvelopeForInvalidTransition() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/business-rule/invalid-transition")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("business.rule_violation"))
                .andExpect(jsonPath("$.error.message").value("هذا الانتقال في الحالة غير مسموح."))
                .andExpect(jsonPath("$.error.messageAr").value("هذا الانتقال في الحالة غير مسموح."))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void businessRuleFailuresReturnLocalizedEnglishGenericEnvelope() throws Exception {
        mockMvc.perform(get("/test/business-rule").header("Accept-Language", "en"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.error.code").value("business.rule_violation"))
                .andExpect(jsonPath("$.error.message").value("The request violates a business rule."))
                .andExpect(jsonPath("$.error.messageAr").value("ينتهك الطلب قاعدة عمل."))
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void authenticationFailuresReturnLocalizedUnauthorizedEnvelope() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/test/authentication-failed")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value("فشل المصادقة."))
                .andExpect(jsonPath("$.error.messageAr").value("فشل المصادقة."))
                .andExpect(jsonPath("$.error.message")
                        .value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Bad credentials"))))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void authenticationFailuresReturnLocalizedEnglishEnvelope() throws Exception {
        mockMvc.perform(get("/test/authentication-failed").header("Accept-Language", "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value("Authentication failed."))
                .andExpect(jsonPath("$.error.messageAr").value("فشل المصادقة."));
    }

    @Test
    void customerLoginFailuresPreserveTheirSpecificLocalizedCode() throws Exception {
        mockMvc.perform(get("/test/customer-login/email-not-registered")
                        .header("Accept-Language", "ar"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code")
                        .value("security.customer_login.email_not_registered"))
                .andExpect(jsonPath("$.error.message")
                        .value("لا يوجد حساب مسجل بهذا البريد الإلكتروني."))
                .andExpect(jsonPath("$.error.messageAr")
                        .value("لا يوجد حساب مسجل بهذا البريد الإلكتروني."));
    }

    @Test
    void authenticationFailuresNeverReturnTokenContentsInClientEnvelope() throws Exception {
        // Ensure production never returns token contents (SKB §15.2).
        String body = mockMvc.perform(get("/test/authentication-failed-with-token").header("Accept-Language", "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value("Authentication failed."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain(TestController.SAMPLE_JWT)
                .doesNotContain("Bearer ")
                .doesNotContain("eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9")
                .doesNotContain("secret@example.com");
    }

    @Test
    void invalidBearerTokenFailuresNeverReturnTokenContents() throws Exception {
        String body = mockMvc.perform(get("/test/invalid-bearer-token").header("Accept-Language", "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain(TestController.SAMPLE_JWT)
                .doesNotContain("Bearer " + TestController.SAMPLE_JWT)
                .doesNotContain("Invalid bearer token");
    }

    @Test
    void jwtExceptionFailuresNeverReturnTokenContents() throws Exception {
        String body = mockMvc.perform(get("/test/jwt-exception").header("Accept-Language", "en"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value("Authentication failed."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain(TestController.SAMPLE_JWT)
                .doesNotContain("An error occurred while attempting to decode the Jwt");
    }

    @Test
    void unexpectedFailuresNeverReturnTokenContentsInClientEnvelope() throws Exception {
        String body = mockMvc.perform(get("/test/unexpected-with-token").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("Unexpected server error."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain(TestController.SAMPLE_JWT)
                .doesNotContain(TestController.SAMPLE_REFRESH_TOKEN)
                .doesNotContain(TestController.SAMPLE_OTP)
                .doesNotContain("refresh_token=")
                .doesNotContain("otp=");
    }

    @Test
    void unexpectedFailuresNeverReturnInternalSecretReferencesInClientEnvelope() throws Exception {
        // Ensure production never returns internal secret references (SKB §15.2).
        String body = mockMvc.perform(get("/test/unexpected-with-secret-refs").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("Unexpected server error."))
                .andExpect(jsonPath("$.error.messageAr").value("خطأ غير متوقع في الخادم."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain(TestController.SAMPLE_SECRET_ARN)
                .doesNotContain(TestController.SAMPLE_KMS_ARN)
                .doesNotContain(TestController.SAMPLE_AWS_ACCESS_KEY)
                .doesNotContain(TestController.SAMPLE_API_KEY)
                .doesNotContain(TestController.SAMPLE_DB_PASSWORD)
                .doesNotContain("password=" + TestController.SAMPLE_DB_PASSWORD)
                .doesNotContain("jdbc:postgresql://db.internal:5432/ikal")
                .doesNotContain("-----BEGIN PRIVATE KEY-----")
                .doesNotContain(TestController.SAMPLE_PRIVATE_KEY_LINE)
                .doesNotContain("/run/secrets/db_password")
                .doesNotContain("secrets/production/db-password");
    }

    @Test
    void illegalArgumentFailuresNeverReturnInternalSecretReferences() throws Exception {
        String body = mockMvc.perform(get("/test/bad-request-with-secret-ref").header("Accept-Language", "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andExpect(jsonPath("$.error.message").value("Invalid request."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain(TestController.SAMPLE_SECRET_ARN)
                .doesNotContain(TestController.SAMPLE_API_KEY)
                .doesNotContain("api_key=");
    }

    @Test
    void integrationFailuresNeverReturnInternalSecretReferencesFromExceptionText() throws Exception {
        // Localizer uses catalog keys only; even if detail text had secrets it must not surface.
        String body = mockMvc.perform(get("/test/integration-error").header("Accept-Language", "en"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error.code").value("integration.error"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain("arn:aws:secretsmanager")
                .doesNotContain("AKIA")
                .doesNotContain("sk_live_")
                .doesNotContain("BEGIN PRIVATE KEY");
    }

    @Test
    void illegalArgumentFailuresReturnLocalizedBadRequestEnvelopeWithoutRawExceptionText() throws Exception {
        mockMvc.perform(get("/test/bad-request").header("Accept-Language", "en"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andExpect(jsonPath("$.error.message").value("Invalid request."))
                .andExpect(jsonPath("$.error.messageAr").value("طلب غير صالح."))
                .andExpect(jsonPath("$.error.message")
                        .value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Invalid status"))));
    }

    @Test
    void unexpectedFailuresReturnSafeLocalizedInternalErrorEnvelope() throws Exception {
        mockMvc.perform(get("/test/unexpected").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("Unexpected server error."))
                .andExpect(jsonPath("$.error.messageAr").value("خطأ غير متوقع في الخادم."))
                .andExpect(jsonPath("$.error.message")
                        .value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("database password"))));
    }

    @Test
    void unexpectedFailuresNeverReturnStackTracesInClientEnvelope() throws Exception {
        // Ensure production never returns stack traces (SKB §15.4).
        String body = mockMvc.perform(get("/test/unexpected-with-stack-clues").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain("at com.")
                .doesNotContain("Caused by:")
                .doesNotContain("StackTrace")
                .doesNotContain("stackTrace")
                .doesNotContain("java.lang.IllegalStateException")
                .doesNotContain("boom-for-stack-test")
                .doesNotContain(".java:");
    }

    @Test
    void dataAccessFailuresReturnSafeInternalErrorWithoutSqlInClientEnvelope() throws Exception {
        // Ensure production never returns SQL errors (SKB §15.2).
        UUID requestId = UUID.randomUUID();

        String body = mockMvc.perform(get("/test/data-access-sql-error")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("Unexpected server error."))
                .andExpect(jsonPath("$.error.messageAr").value("خطأ غير متوقع في الخادم."))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain("SELECT")
                .doesNotContain("FROM brands")
                .doesNotContain("api_token")
                .doesNotContain("tok_live_secret")
                .doesNotContain("PSQLException")
                .doesNotContain("BadSqlGrammarException")
                .doesNotContain("relation \"brands\"")
                .doesNotContain("does not exist")
                .doesNotContain("PreparedStatementCallback")
                .doesNotContain("ERROR:");
    }

    @Test
    void dataAccessFailuresReturnLocalizedArabicInternalErrorWithoutSql() throws Exception {
        String body = mockMvc.perform(get("/test/data-access-sql-error").header("Accept-Language", "ar"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("خطأ غير متوقع في الخادم."))
                .andExpect(jsonPath("$.error.messageAr").value("خطأ غير متوقع في الخادم."))
                .andExpect(jsonPath("$.meta.direction").value("RTL"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain("SELECT")
                .doesNotContain("brands")
                .doesNotContain("PSQLException");
    }

    @Test
    void persistenceFailuresNeverReturnSqlErrorsInClientEnvelope() throws Exception {
        String body = mockMvc.perform(get("/test/persistence-sql-error").header("Accept-Language", "en"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("Unexpected server error."))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .doesNotContain("could not extract ResultSet")
                .doesNotContain("password_hash")
                .doesNotContain("SQLGrammarException")
                .doesNotContain("column \"password_hash\"");
    }

    @Test
    void productionSafeErrorRegressionMatrixNeverDisclosesInternalFailureDetails() throws Exception {
        for (String endpoint : List.of(
                "/test/unexpected-with-stack-clues",
                "/test/unexpected-with-token",
                "/test/unexpected-with-secret-refs",
                "/test/data-access-sql-error",
                "/test/persistence-sql-error")) {
            String body = mockMvc.perform(get(endpoint).header("Accept-Language", "en"))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.error.code").value("internal.error"))
                    .andExpect(jsonPath("$.error.message").value("Unexpected server error."))
                    .andExpect(jsonPath("$.meta.requestId").isNotEmpty())
                    .andReturn().getResponse().getContentAsString();

            assertThat(body)
                    .as("safe production error body for %s", endpoint)
                    .doesNotContain(
                            "at com.", "Caused by:", ".java:", "java.lang.",
                            TestController.SAMPLE_JWT, TestController.SAMPLE_REFRESH_TOKEN,
                            TestController.SAMPLE_OTP, TestController.SAMPLE_SECRET_ARN,
                            TestController.SAMPLE_KMS_ARN, TestController.SAMPLE_API_KEY,
                            TestController.SAMPLE_DB_PASSWORD, "SELECT", "PSQLException",
                            "SQLGrammarException", "password_hash", "BEGIN PRIVATE KEY");
        }
    }

    private static MessageService messageService() {
        StaticMessageSource source = new StaticMessageSource();
        source.addMessage("error.validation.failed", Locale.ENGLISH, "Validation failed.");
        source.addMessage(
                "error.validation.failed", Locale.forLanguageTag("ar"), "فشل التحقق من صحة البيانات.");
        source.addMessage(MessageCatalog.VALIDATION_REQUIRED, Locale.ENGLISH, "must not be blank");
        source.addMessage(MessageCatalog.VALIDATION_REQUIRED, Locale.forLanguageTag("ar"), "يجب ألا يكون فارغاً");
        source.addMessage("error.access.denied", Locale.ENGLISH, "Access denied.");
        source.addMessage("error.access.denied", Locale.forLanguageTag("ar"), "تم رفض الوصول.");
        source.addMessage(
                "error.not_found_or_access_denied",
                Locale.ENGLISH,
                "The resource was not found or you do not have access.");
        source.addMessage(
                "error.not_found_or_access_denied",
                Locale.forLanguageTag("ar"),
                "لم يتم العثور على المورد أو لا تملك صلاحية الوصول.");
        source.addMessage(
                "order.not_found_or_access_denied",
                Locale.ENGLISH,
                "Order was not found or you do not have access.");
        source.addMessage(
                "order.not_found_or_access_denied",
                Locale.forLanguageTag("ar"),
                "لم يتم العثور على الطلب أو لا تملك صلاحية الوصول.");
        source.addMessage("error.upload.failed", Locale.ENGLISH, "File upload failed.");
        source.addMessage("error.upload.failed", Locale.forLanguageTag("ar"), "فشل رفع الملف.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_TOO_LARGE,
                Locale.ENGLISH,
                "The file exceeds the maximum allowed size.");
        source.addMessage(
                MessageCatalog.UPLOAD_FILE_TOO_LARGE,
                Locale.forLanguageTag("ar"),
                "يتجاوز الملف الحد الأقصى المسموح للحجم.");
        source.addMessage(
                "error.rate_limit.exceeded", Locale.ENGLISH, "Rate limit exceeded. Please try again later.");
        source.addMessage(
                "error.rate_limit.exceeded",
                Locale.forLanguageTag("ar"),
                "تم تجاوز حد المعدل. يُرجى المحاولة لاحقاً.");
        source.addMessage(
                MessageCatalog.RATE_LIMIT_OTP,
                Locale.ENGLISH,
                "Too many verification code requests. Please try again later.");
        source.addMessage(
                MessageCatalog.RATE_LIMIT_OTP,
                Locale.forLanguageTag("ar"),
                "طلبات رمز التحقق كثيرة جداً. يُرجى المحاولة لاحقاً.");
        source.addMessage(
                "error.integration.error", Locale.ENGLISH, "An external integration error occurred.");
        source.addMessage(
                "error.integration.error", Locale.forLanguageTag("ar"), "حدث خطأ في التكامل الخارجي.");
        source.addMessage(
                MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE,
                Locale.ENGLISH,
                "The external provider is temporarily unavailable.");
        source.addMessage(
                MessageCatalog.INTEGRATION_PROVIDER_UNAVAILABLE,
                Locale.forLanguageTag("ar"),
                "مزود الخدمة الخارجي غير متاح مؤقتاً.");
        source.addMessage(
                "error.business.rule_violation", Locale.ENGLISH, "The request violates a business rule.");
        source.addMessage(
                "error.business.rule_violation", Locale.forLanguageTag("ar"), "ينتهك الطلب قاعدة عمل.");
        source.addMessage(
                "business.duplicate.carrier_whatsapp",
                Locale.ENGLISH,
                "A carrier with this WhatsApp number already exists.");
        source.addMessage(
                "business.duplicate.carrier_whatsapp",
                Locale.forLanguageTag("ar"),
                "يوجد ناقل مسجل برقم واتساب هذا مسبقاً.");
        source.addMessage(
                MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION,
                Locale.ENGLISH,
                "This status transition is not allowed.");
        source.addMessage(
                MessageCatalog.BUSINESS_STATE_INVALID_TRANSITION,
                Locale.forLanguageTag("ar"),
                "هذا الانتقال في الحالة غير مسموح.");
        source.addMessage(
                "error.security.authentication_failed", Locale.ENGLISH, "Authentication failed.");
        source.addMessage(
                "error.security.authentication_failed", Locale.forLanguageTag("ar"), "فشل المصادقة.");
        source.addMessage("error.security.customer_login.email_not_registered", Locale.ENGLISH,
                "No account is registered with this email address.");
        source.addMessage("error.security.customer_login.email_not_registered", Locale.forLanguageTag("ar"),
                "لا يوجد حساب مسجل بهذا البريد الإلكتروني.");
        source.addMessage("error.request.invalid", Locale.ENGLISH, "Invalid request.");
        source.addMessage("error.request.invalid", Locale.forLanguageTag("ar"), "طلب غير صالح.");
        source.addMessage("error.internal", Locale.ENGLISH, "Unexpected server error.");
        source.addMessage("error.internal", Locale.forLanguageTag("ar"), "خطأ غير متوقع في الخادم.");
        return new MessageService(source);
    }

    @Test
    void malformedJsonReturnsSafeBadRequestWithoutParserOrSubmittedContent() throws Exception {
        String body = mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"private-value\""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andExpect(jsonPath("$.error.message").value("Invalid request."))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("private-value", "JsonEOFException", "HttpMessageNotReadableException");
    }

    @Test
    void pathTypeMismatchReturnsSafeBadRequestWithoutRejectedValueOrJavaType() throws Exception {
        String body = mockMvc.perform(get("/test/by-id/not-a-secret-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("not-a-secret-uuid", "java.util.UUID", "MethodArgumentTypeMismatchException");
    }

    @Test
    void missingParameterReturnsSafeBadRequestWithoutFrameworkDiagnostics() throws Exception {
        String body = mockMvc.perform(get("/test/required-parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body).doesNotContain("MissingServletRequestParameterException", "Required request parameter");
    }

    @Test
    void unsupportedMethodAndMediaTypeKeepProtocolStatusAndSafeEnvelope() throws Exception {
        mockMvc.perform(get("/test/validation"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(jsonPath("$.error.code").value("request.invalid"));

        String body = mockMvc.perform(post("/test/validation")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("password=must-not-leak"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("password=must-not-leak", "HttpMediaTypeNotSupportedException");
    }

    @RestController
    public static class TestController {

        /** Realistic-looking JWT compact form used only in exception messages for leak tests. */
        static final String SAMPLE_JWT =
                "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.dozjgNryP4J3jVmNHl0w5N_XgL0n3I9PlFUP0THsR8U";

        static final String SAMPLE_REFRESH_TOKEN = "rt_live_9f8e7d6c5b4a3210abcdef";

        static final String SAMPLE_OTP = "482913";

        /** Synthetic secret-manager ARN used only in exception messages for leak tests. */
        static final String SAMPLE_SECRET_ARN =
                "arn:aws:secretsmanager:eu-central-1:123456789012:secret:ikal/prod/db-password-AbCdEf";

        static final String SAMPLE_KMS_ARN =
                "arn:aws:kms:eu-central-1:123456789012:key/11111111-2222-3333-4444-555555555555";

        static final String SAMPLE_AWS_ACCESS_KEY = "AKIAIOSFODNN7EXAMPLE";

        static final String SAMPLE_API_KEY = "sk_live_51FakeKeyForLeakTestOnly000000";

        static final String SAMPLE_DB_PASSWORD = "Pr0d_DB_P@ssw0rd_Never_Return";

        static final String SAMPLE_PRIVATE_KEY_LINE =
                "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQC7leaktestonly";

        @PostMapping("/test/validation")
        ApiResponse<TestRequest> validate(@Valid @RequestBody TestRequest request) {
            return ApiResponse.success(request, UUID.randomUUID(), "en");
        }

        @GetMapping("/test/by-id/{id}")
        void byId(@PathVariable UUID id) {
        }

        @GetMapping("/test/required-parameter")
        void requiredParameter(@RequestParam String query) {
        }

        @GetMapping("/test/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("Missing permission");
        }

        @GetMapping("/test/authentication-failed")
        void authenticationFailed() {
            throw new BadCredentialsException("Bad credentials for user secret@example.com");
        }

        @GetMapping("/test/authentication-failed-with-token")
        void authenticationFailedWithToken() {
            throw new BadCredentialsException(
                    "Bad credentials for user secret@example.com with Bearer " + SAMPLE_JWT);
        }

        @GetMapping("/test/customer-login/email-not-registered")
        void customerLoginEmailNotRegistered() {
            throw CustomerLoginException.emailNotRegistered();
        }

        @GetMapping("/test/invalid-bearer-token")
        void invalidBearerToken() {
            throw new InvalidBearerTokenException("Invalid bearer token: Bearer " + SAMPLE_JWT);
        }

        @GetMapping("/test/jwt-exception")
        void jwtException() {
            throw new BadJwtException(
                    "An error occurred while attempting to decode the Jwt: " + SAMPLE_JWT, null);
        }

        @GetMapping("/test/not-found-or-access-denied")
        void notFoundOrAccessDeniedGeneric() {
            throw NotFoundOrAccessDeniedException.generic();
        }

        @GetMapping("/test/not-found-or-access-denied/order")
        void notFoundOrAccessDeniedOrder() {
            throw NotFoundOrAccessDeniedException.forResource("order");
        }

        @GetMapping("/test/upload-failed")
        void uploadFailedGeneric() {
            throw UploadException.generic();
        }

        @GetMapping("/test/upload-failed/too-large")
        void uploadFailedTooLarge() {
            throw UploadException.tooLarge();
        }

        @GetMapping("/test/rate-limit")
        void rateLimitGeneric() {
            throw RateLimitException.generic();
        }

        @GetMapping("/test/rate-limit/otp")
        void rateLimitOtp() {
            throw RateLimitException.otp();
        }

        @GetMapping("/test/integration-error")
        void integrationErrorGeneric() {
            throw IntegrationException.generic();
        }

        @GetMapping("/test/integration-error/provider-unavailable")
        void integrationErrorProviderUnavailable() {
            throw IntegrationException.providerUnavailable();
        }

        @GetMapping("/test/business-rule")
        void businessRuleGeneric() {
            throw BusinessRuleException.generic();
        }

        @GetMapping("/test/business-rule/invalid-transition")
        void businessRuleInvalidTransition() {
            throw BusinessRuleException.invalidTransition();
        }

        @GetMapping("/test/data-integrity/carrier-whatsapp")
        void carrierWhatsappConflict() {
            throw new DataIntegrityViolationException(
                    "carrier uniqueness conflict",
                    new IllegalStateException("uq_delivery_carrier_whatsapp"));
        }

        @GetMapping("/test/bad-request")
        void badRequest() {
            throw new IllegalArgumentException("Invalid status");
        }

        @GetMapping("/test/bad-request-with-secret-ref")
        void badRequestWithSecretRef() {
            throw new IllegalArgumentException(
                    "Invalid config api_key=" + SAMPLE_API_KEY + " secret=" + SAMPLE_SECRET_ARN);
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("database password leaked");
        }

        @GetMapping("/test/unexpected-with-secret-refs")
        void unexpectedWithSecretRefs() {
            throw new IllegalStateException(
                    "Failed loading secret "
                            + SAMPLE_SECRET_ARN
                            + " kms="
                            + SAMPLE_KMS_ARN
                            + " accessKey="
                            + SAMPLE_AWS_ACCESS_KEY
                            + " jdbc:postgresql://db.internal:5432/ikal?user=ikal&password="
                            + SAMPLE_DB_PASSWORD
                            + " api_key="
                            + SAMPLE_API_KEY
                            + " path=/run/secrets/db_password secrets/production/db-password "
                            + "-----BEGIN PRIVATE KEY-----\n"
                            + SAMPLE_PRIVATE_KEY_LINE
                            + "\n-----END PRIVATE KEY-----");
        }

        @GetMapping("/test/unexpected-with-stack-clues")
        void unexpectedWithStackClues() {
            throw new IllegalStateException("boom-for-stack-test");
        }

        @GetMapping("/test/unexpected-with-token")
        void unexpectedWithToken() {
            throw new IllegalStateException(
                    "token pipeline failed refresh_token=" + SAMPLE_REFRESH_TOKEN
                            + " access=" + SAMPLE_JWT
                            + " otp=" + SAMPLE_OTP);
        }

        @GetMapping("/test/data-access-sql-error")
        void dataAccessSqlError() {
            // Realistic Spring/JDBC failure text that must never reach the client body.
            throw new BadSqlGrammarException(
                    "PreparedStatementCallback",
                    "SELECT * FROM brands WHERE api_token = 'tok_live_secret'",
                    new SQLException("ERROR: relation \"brands\" does not exist Position: 15"));
        }

        @GetMapping("/test/persistence-sql-error")
        void persistenceSqlError() {
            throw new PersistenceException(
                    "org.hibernate.exception.SQLGrammarException: could not extract ResultSet "
                            + "[ERROR: column \"password_hash\" does not exist]");
        }
    }

    public record TestRequest(@NotBlank String name) {
    }
}
