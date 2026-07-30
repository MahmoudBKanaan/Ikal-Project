package com.ikal.ops.common.api;

import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.exception.AccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.BusinessRuleErrorLocalizer;
import com.ikal.ops.common.exception.GlobalExceptionHandler;
import com.ikal.ops.common.exception.IntegrationErrorLocalizer;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedErrorLocalizer;
import com.ikal.ops.common.exception.RateLimitErrorLocalizer;
import com.ikal.ops.common.exception.UploadErrorLocalizer;
import com.ikal.ops.common.exception.ValidationErrorLocalizer;
import com.ikal.ops.common.i18n.MessageService;
import com.ikal.ops.complaint.dto.CreateCustomerComplaintRequest;
import com.ikal.ops.hr.dto.CreateEmployeeRequest;
import com.ikal.ops.recruitment.dto.PublicJobApplicationRequest;
import jakarta.validation.Valid;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Cross-module API coverage for SKB Arabic validation handling.
 *
 * <p>Uses production request DTOs so complaint, recruitment, and HR constraints are proven to
 * produce the standard localized failure envelope under {@code Accept-Language: ar}.
 */
@Tag("unit")
class ArabicValidationAcrossModulesApiTest {

    private static final String REQUIRED_AR = "يجب ألا يكون فارغاً";

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        MessageService messages = new MessageService(messageSource());
        GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler(
                new ValidationErrorLocalizer(messages),
                new AccessDeniedErrorLocalizer(messages),
                new NotFoundOrAccessDeniedErrorLocalizer(messages),
                new UploadErrorLocalizer(messages),
                new RateLimitErrorLocalizer(messages),
                new IntegrationErrorLocalizer(messages),
                new BusinessRuleErrorLocalizer(messages),
                messages);

        mockMvc = MockMvcBuilders.standaloneSetup(new ModuleValidationProbeController())
                .addFilters(new RequestContextFilter())
                .setControllerAdvice(exceptionHandler)
                .setValidator(validator)
                .build();
    }

    @AfterEach
    void clearRequestState() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void complaintValidationReturnsArabicTopLevelAndFieldMessages() throws Exception {
        performInvalidArabicRequest("/api/v1/probe/validation/complaints")
                .andExpect(jsonPath("$.error.fieldErrors[*].field", hasItem("subject")))
                .andExpect(jsonPath(
                        "$.error.fieldErrors[?(@.field == 'subject')].message", hasItem(REQUIRED_AR)))
                .andExpect(jsonPath("$.error.fieldErrors[*].field", hasItem("description")));
    }

    @Test
    void recruitmentValidationReturnsArabicTopLevelAndFieldMessages() throws Exception {
        performInvalidArabicRequest("/api/v1/probe/validation/recruitment")
                .andExpect(jsonPath("$.error.fieldErrors[*].field", hasItem("applicantName")))
                .andExpect(jsonPath(
                        "$.error.fieldErrors[?(@.field == 'applicantName')].message", hasItem(REQUIRED_AR)))
                .andExpect(jsonPath("$.error.fieldErrors[*].field", hasItem("applicantEmail")));
    }

    @Test
    void hrValidationReturnsArabicTopLevelAndFieldMessages() throws Exception {
        performInvalidArabicRequest("/api/v1/probe/validation/hr")
                .andExpect(jsonPath("$.error.fieldErrors[*].field", hasItem("employeeNumber")))
                .andExpect(jsonPath(
                        "$.error.fieldErrors[?(@.field == 'employeeNumber')].message", hasItem(REQUIRED_AR)))
                .andExpect(jsonPath("$.error.fieldErrors[*].field", hasItem("fullNameAr")));
    }

    private org.springframework.test.web.servlet.ResultActions performInvalidArabicRequest(String path)
            throws Exception {
        return mockMvc.perform(post(path)
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value(ErrorCodes.VALIDATION_FAILED))
                .andExpect(jsonPath("$.error.message").value("فشل التحقق من صحة البيانات."))
                .andExpect(jsonPath("$.error.messageAr").value("فشل التحقق من صحة البيانات."))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL));
    }

    private static ResourceBundleMessageSource messageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return source;
    }

    @RestController
    static class ModuleValidationProbeController {

        @PostMapping("/api/v1/probe/validation/complaints")
        ApiResponse<Void> validateComplaint(@Valid @RequestBody CreateCustomerComplaintRequest request) {
            return ApiResponse.success(null);
        }

        @PostMapping("/api/v1/probe/validation/recruitment")
        ApiResponse<Void> validateApplication(@Valid @RequestBody PublicJobApplicationRequest request) {
            return ApiResponse.success(null);
        }

        @PostMapping("/api/v1/probe/validation/hr")
        ApiResponse<Void> validateEmployee(@Valid @RequestBody CreateEmployeeRequest request) {
            return ApiResponse.success(null);
        }
    }
}
