package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.context.ClientIpResolver;
import com.ikal.ops.common.exception.AccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.BusinessRuleErrorLocalizer;
import com.ikal.ops.common.exception.GlobalExceptionHandler;
import com.ikal.ops.common.exception.IntegrationErrorLocalizer;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.RateLimitErrorLocalizer;
import com.ikal.ops.common.exception.UploadErrorLocalizer;
import com.ikal.ops.common.exception.ValidationErrorLocalizer;
import com.ikal.ops.common.i18n.MessageService;
import com.ikal.ops.security.SafeAuthenticationEntryPoint;
import com.ikal.ops.security.service.AuthService;
import com.ikal.ops.security.service.BrowserSessionService;
import com.ikal.ops.security.service.LoginEndpointRateLimits;
import java.util.Locale;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.slf4j.MDC;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

class ArabicAuthErrorTest {

    private static final String ARABIC_AUTHENTICATION_FAILED = "فشل المصادقة.";
    private static final String ARABIC_VALIDATION_FAILED = "فشل التحقق من صحة البيانات.";

    private AuthService authService;
    private MessageService messageService;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        authService = Mockito.mock(AuthService.class);
        messageService = new MessageService(messageSource());
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        ClientIpResolver clientIpResolver = Mockito.mock(ClientIpResolver.class);
        when(clientIpResolver.resolve(any())).thenReturn("127.0.0.1");
        LoginEndpointRateLimits rateLimits = Mockito.mock(LoginEndpointRateLimits.class);
        BrowserSessionService browserSessionService = Mockito.mock(BrowserSessionService.class);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new AuthController(
                                authService, clientIpResolver, rateLimits, browserSessionService))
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

    @Test
    void loginFailureReturnsGenericArabicRtlEnvelopeWithoutEnumerationDetails() throws Exception {
        when(authService.login(any())).thenThrow(new BadCredentialsException(
                "No account for secret@example.com with Bearer secret-token"));

        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .header("Accept-Language", "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"secret@example.com\",\"password\":\"wrong password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("security.authentication_failed"))
                .andExpect(jsonPath("$.error.message").value(ARABIC_AUTHENTICATION_FAILED))
                .andExpect(jsonPath("$.error.messageAr").value(ARABIC_AUTHENTICATION_FAILED))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"))
                .andReturn().getResponse().getContentAsString();

        assertThat(body)
                .doesNotContain("No account")
                .doesNotContain("secret@example.com")
                .doesNotContain("secret-token")
                .doesNotContain("Bearer");
    }

    @Test
    void invalidAuthDtoReturnsArabicValidationEnvelopeBeforeServiceCall() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .header("Accept-Language", "ar-SA")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-an-email\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("validation.failed"))
                .andExpect(jsonPath("$.error.message").value(ARABIC_VALIDATION_FAILED))
                .andExpect(jsonPath("$.error.messageAr").value(ARABIC_VALIDATION_FAILED))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));

        Mockito.verifyNoInteractions(authService);
    }

    @Test
    void securityEntryPointReturnsArabicRtlEnvelopeWithoutBearerDiagnostics() throws Exception {
        SafeAuthenticationEntryPoint entryPoint = new SafeAuthenticationEntryPoint(
                new ObjectMapper().findAndRegisterModules(), messageService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addPreferredLocale(Locale.forLanguageTag("ar"));
        request.addHeader("Accept-Language", "ar");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new BadCredentialsException(
                "Invalid bearer token eyJhbGciOiJIUzI1NiJ9.secret"));

        assertThat(response.getStatus()).isEqualTo(401);
        String body = response.getContentAsString();
        assertThat(body)
                .contains("\"message\":\"" + ARABIC_AUTHENTICATION_FAILED + "\"")
                .contains("\"messageAr\":\"" + ARABIC_AUTHENTICATION_FAILED + "\"")
                .contains("\"locale\":\"ar\"")
                .contains("\"direction\":\"RTL\"")
                .doesNotContain("Invalid bearer token")
                .doesNotContain("eyJhbGciOiJIUzI1NiJ9");
    }

    private static ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }
}
