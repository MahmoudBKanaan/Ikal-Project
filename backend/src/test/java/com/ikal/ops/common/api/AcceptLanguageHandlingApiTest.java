package com.ikal.ops.common.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.context.RequestContextFilter;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.common.i18n.LocalizedDisplayFieldResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP contract tests for SKB section 8.4 {@code Accept-Language} handling.
 *
 * <p>The filter must resolve the locale once per request and make the same locale available to
 * response metadata and localized public/customer display-field selection.
 */
@Tag("unit")
class AcceptLanguageHandlingApiTest {

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new LocaleProbeController())
                .addFilters(new RequestContextFilter())
                .build();
    }

    @AfterEach
    void clearRequestState() {
        MDC.clear();
        RequestContextHolder.clear();
    }

    @Test
    void weightedRegionalArabicHeaderSelectsArabicAndRtlMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/public/locale-probe")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ar-SA,ar;q=0.9,en;q=0.8")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("قهوة عربية"))
                .andExpect(jsonPath("$.meta.locale").value("ar-sa"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_RTL));
    }

    @Test
    void englishHeaderSelectsEnglishAndLtrMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/public/locale-probe")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("Arabic coffee"))
                .andExpect(jsonPath("$.meta.locale").value("en-us"))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_LTR));
    }

    @Test
    void missingHeaderDefaultsToEnglish() throws Exception {
        mockMvc.perform(get("/api/v1/public/locale-probe").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("Arabic coffee"))
                .andExpect(jsonPath("$.meta.locale").value(ApiMeta.DEFAULT_LOCALE))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_LTR));
    }

    @Test
    void wildcardHeaderFallsBackToEnglishInsteadOfBecomingAResponseLocale() throws Exception {
        mockMvc.perform(get("/api/v1/public/locale-probe")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "*")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("Arabic coffee"))
                .andExpect(jsonPath("$.meta.locale").value(ApiMeta.DEFAULT_LOCALE))
                .andExpect(jsonPath("$.meta.direction").value(ApiMeta.DIRECTION_LTR));
    }

    @RestController
    static class LocaleProbeController {

        @GetMapping("/api/v1/public/locale-probe")
        ApiResponse<LocaleProbe> getLocalizedValue() {
            return RequestContextHolder.get()
                    .map(context -> ApiResponse.success(
                            new LocaleProbe(LocalizedDisplayFieldResolver.resolve(
                                    "قهوة عربية", "Arabic coffee", context.locale())),
                            context.toApiMeta()))
                    .orElseGet(() -> ApiResponse.success(new LocaleProbe("Arabic coffee")));
        }
    }

    record LocaleProbe(String displayName) {}
}
