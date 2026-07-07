package com.ikal.ops.common.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.ApiResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        this.mockMvc = MockMvcBuilders
                .standaloneSetup(new TestController())
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void validationFailuresReturnStandardEnvelopeWithFieldErrors() throws Exception {
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(post("/test/validation")
                        .header("X-Request-Id", requestId)
                        .header("Accept-Language", "ar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.data").doesNotExist())
                .andExpect(jsonPath("$.error.code").value("validation.failed"))
                .andExpect(jsonPath("$.error.message").value("Validation failed"))
                .andExpect(jsonPath("$.error.fieldErrors[0].field").value("name"))
                .andExpect(jsonPath("$.error.fieldErrors[0].code").value("NotBlank"))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"));
    }

    @Test
    void accessDeniedFailuresReturnForbiddenEnvelope() throws Exception {
        mockMvc.perform(get("/test/access-denied"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("security.access_denied"))
                .andExpect(jsonPath("$.error.message").value("Access denied"))
                .andExpect(jsonPath("$.error.details").isArray())
                .andExpect(jsonPath("$.error.fieldErrors").isArray());
    }

    @Test
    void illegalArgumentFailuresReturnBadRequestEnvelope() throws Exception {
        mockMvc.perform(get("/test/bad-request"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andExpect(jsonPath("$.error.message").value("Invalid status"));
    }

    @Test
    void unexpectedFailuresReturnSafeInternalErrorEnvelope() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("internal.error"))
                .andExpect(jsonPath("$.error.message").value("Unexpected server error"))
                .andExpect(jsonPath("$.error.message").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("database password"))));
    }

    @RestController
    public static class TestController {

        @PostMapping("/test/validation")
        ApiResponse<TestRequest> validate(@Valid @RequestBody TestRequest request) {
            return ApiResponse.success(request, UUID.randomUUID(), "en");
        }

        @GetMapping("/test/access-denied")
        void accessDenied() {
            throw new AccessDeniedException("Missing permission");
        }

        @GetMapping("/test/bad-request")
        void badRequest() {
            throw new IllegalArgumentException("Invalid status");
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("database password leaked");
        }
    }

    public record TestRequest(@NotBlank String name) {
    }
}
