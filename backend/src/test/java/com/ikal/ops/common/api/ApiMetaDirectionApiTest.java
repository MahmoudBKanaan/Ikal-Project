package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API-level tests for {@link ApiMeta#direction()} on the standard response envelope (SKB §8.8,
 * §15.3).
 *
 * <p><strong>Add API tests for {@code ApiMeta.direction}.</strong>
 *
 * <p>Covers:
 *
 * <ul>
 *   <li>JSON wire format: {@code meta.direction} is present and is {@code LTR} or {@code RTL}
 *   <li>Arabic {@code Accept-Language} → {@code RTL}
 *   <li>English / missing locale → {@code LTR}
 *   <li>Success and failure envelopes
 *   <li>Jackson serialization of {@link ApiMeta} / {@link ApiResponse}
 * </ul>
 */
@Tag("unit")
class ApiMetaDirectionApiTest {

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.standaloneSetup(new DirectionProbeController())
                .addFilters(new RequestContextFilter())
                .build();
        this.objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void successEnvelope_arabicAcceptLanguage_setsMetaDirectionRtl() throws Exception {
        // Add API tests for ApiMeta.direction — Arabic → RTL
        UUID requestId = UUID.randomUUID();

        mockMvc.perform(get("/api/v1/probe/direction")
                        .header(RequestContextFilter.REQUEST_ID_HEADER, requestId.toString())
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data").value("ok"))
                .andExpect(jsonPath("$.meta.requestId").value(requestId.toString()))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void successEnvelope_arabicSaudiAcceptLanguage_setsMetaDirectionRtl() throws Exception {
        mockMvc.perform(get("/api/v1/probe/direction")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar-SA,ar;q=0.9,en;q=0.8")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                // Locale is normalized (lowercase, hyphen): ar-SA → ar-sa
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void successEnvelope_arabicEgyptAcceptLanguage_setsRtlOnTheSerializedResponse() throws Exception {
        mockMvc.perform(get("/api/v1/probe/direction")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "AR-EG")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.meta.locale").value("ar-eg"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL));
    }

    @Test
    void rtlDirectionIsRequestScopedAndDoesNotLeakIntoFollowingEnglishResponse() throws Exception {
        mockMvc.perform(get("/api/v1/probe/direction")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL));

        mockMvc.perform(get("/api/v1/probe/direction")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_LTR));
    }

    @Test
    void successEnvelope_englishAcceptLanguage_setsMetaDirectionLtr() throws Exception {
        // Add API tests for ApiMeta.direction — English → LTR
        mockMvc.perform(get("/api/v1/probe/direction")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en-US")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.locale").value("en-us"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_LTR))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void successEnvelope_missingAcceptLanguage_defaultsToLtr() throws Exception {
        mockMvc.perform(get("/api/v1/probe/direction").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void failureEnvelope_arabicAcceptLanguage_setsMetaDirectionRtl() throws Exception {
        mockMvc.perform(get("/api/v1/probe/direction-error")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "ar")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("request.invalid"))
                .andExpect(jsonPath("$.meta.locale").value("ar"))
                .andExpect(jsonPath("$.meta.direction").value("RTL"));
    }

    @Test
    void failureEnvelope_englishAcceptLanguage_setsMetaDirectionLtr() throws Exception {
        mockMvc.perform(get("/api/v1/probe/direction-error")
                        .header(RequestContextFilter.ACCEPT_LANGUAGE_HEADER, "en")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));
    }

    @Test
    void jacksonSerializesMetaDirectionAsTopLevelJsonField() throws Exception {
        UUID requestId = UUID.randomUUID();
        ApiResponse<String> arabic =
                ApiResponse.success("payload", requestId, "ar");
        ApiResponse<String> english =
                ApiResponse.success("payload", requestId, "en");

        JsonNode arabicJson = objectMapper.readTree(objectMapper.writeValueAsString(arabic));
        JsonNode englishJson = objectMapper.readTree(objectMapper.writeValueAsString(english));

        assertThat(arabicJson.path("meta").path("direction").asText()).isEqualTo("RTL");
        assertThat(arabicJson.path("meta").path("locale").asText()).isEqualTo("ar");
        assertThat(englishJson.path("meta").path("direction").asText()).isEqualTo("LTR");
        assertThat(englishJson.path("meta").path("locale").asText()).isEqualTo("en");

        // Direction is never blank on serialized meta.
        assertThat(arabicJson.path("meta").path("direction").asText()).isNotBlank();
        assertThat(englishJson.path("meta").path("direction").asText()).isNotBlank();
    }

    @Test
    void jacksonSerializesFailureMetaDirectionFromLocale() throws Exception {
        UUID requestId = UUID.randomUUID();
        ApiError error = ApiError.of(ErrorCodes.REQUEST_INVALID, "Invalid request.");
        String json = objectMapper.writeValueAsString(ApiResponse.failure(error, requestId, "ar-SA"));
        JsonNode node = objectMapper.readTree(json);

        assertThat(node.path("success").asBoolean()).isFalse();
        assertThat(node.path("meta").path("direction").asText()).isEqualTo("RTL");
        assertThat(node.path("meta").path("locale").asText()).isEqualTo("ar-sa");
    }

    @Test
    void directionConstantsAndLocaleMapping_matchSkbRules() {
        // Add API tests for ApiMeta.direction — unit mapping contract used by the API layer.
        assertThat(ApiMeta.DIRECTION_RTL).isEqualTo("RTL");
        assertThat(ApiMeta.DIRECTION_LTR).isEqualTo("LTR");
        assertThat(ApiMeta.directionForLocale("ar")).isEqualTo("RTL");
        assertThat(ApiMeta.directionForLocale("ar-SA")).isEqualTo("RTL");
        assertThat(ApiMeta.directionForLocale("en")).isEqualTo("LTR");
        assertThat(ApiMeta.directionForLocale(null)).isEqualTo("LTR");
    }

    @Test
    void explicitDirectionOnFactory_isSerializedUnchanged() throws Exception {
        UUID requestId = UUID.randomUUID();
        // English locale with explicit RTL (allowed override after normalization).
        ApiResponse<String> response =
                ApiResponse.success("ok", requestId, "en", ApiMeta.DIRECTION_RTL);
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(response));

        assertThat(json.path("meta").path("locale").asText()).isEqualTo("en");
        assertThat(json.path("meta").path("direction").asText()).isEqualTo("RTL");
    }

    /**
     * Probe controller that builds the standard {@link ApiResponse} envelope from request context
     * (as production controllers should).
     */
    @RestController
    static class DirectionProbeController {

        @GetMapping("/api/v1/probe/direction")
        ApiResponse<String> success() {
            return RequestContextHolder.get()
                    .map(ctx -> ApiResponse.success("ok", ctx.toApiMeta()))
                    .orElseGet(() -> ApiResponse.success("ok"));
        }

        @GetMapping("/api/v1/probe/direction-error")
        ApiResponse<Void> failure() {
            ApiError error = new ApiError(
                    ErrorCodes.REQUEST_INVALID,
                    "Invalid request.",
                    "طلب غير صالح.",
                    List.of());
            return RequestContextHolder.get()
                    .map(ctx -> ApiResponse.<Void>failure(error, ctx.toApiMeta()))
                    .orElseGet(() -> ApiResponse.failure(error));
        }
    }
}
