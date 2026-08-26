package com.ikal.ops.audit.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.service.AuditQueryService;
import com.ikal.ops.audit.service.SecurityEventResolutionService;
import com.ikal.ops.common.api.ManagementListPaginationAdvice;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SecurityAlertPreviewHttpContractTest {

    @Test
    void writesTheBoundedPreviewAsTheStandardJsonEnvelope() throws Exception {
        AuditQueryService queries = mock(AuditQueryService.class);
        AuditService audit = mock(AuditService.class);
        SecurityEventResolutionService resolutions = mock(SecurityEventResolutionService.class);
        UUID eventId = UUID.fromString("00000000-0000-4000-8000-000000000001");
        Instant createdAt = Instant.parse("2026-08-24T14:00:32.907772Z");
        when(queries.searchSecurityEvents(any(SecurityEventSearchRequest.class)))
                .thenReturn(List.of(new SecurityEventResponse(
                        eventId,
                        UUID.fromString("00000000-0000-4000-8000-000000000002"),
                        null,
                        "auth.login.account_locked",
                        "high",
                        "127.0.0.1",
                        "test-agent",
                        UUID.randomUUID(),
                        "{}",
                        createdAt,
                        null,
                        null,
                        null)));

        ObjectMapper productionMapper = new ObjectMapper()
                .findAndRegisterModules()
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        MockMvc mvc = MockMvcBuilders
                .standaloneSetup(new AuditController(queries, audit, resolutions))
                .setControllerAdvice(new ManagementListPaginationAdvice())
                .setMessageConverters(new MappingJackson2HttpMessageConverter(productionMapper))
                .build();

        mvc.perform(get("/api/v1/audit/security-events/alerts")
                        .header("Origin", "http://127.0.0.1:6002")
                        .header("Accept-Language", "en")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.error").isEmpty())
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$.data[0].eventType").value("auth.login.account_locked"))
                .andExpect(jsonPath("$.data[0].riskLevel").value("high"))
                .andExpect(jsonPath("$.data[0].createdAt").value(createdAt.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").doesNotExist())
                .andExpect(jsonPath("$.data[0].detailsJson").doesNotExist())
                .andExpect(jsonPath("$.meta.requestId").isString())
                .andExpect(jsonPath("$.meta.timestamp").isString())
                .andExpect(jsonPath("$.meta.locale").value("en"))
                .andExpect(jsonPath("$.meta.direction").value("LTR"));

        verify(audit).recordSensitiveRead("security_alert_preview", null);
    }
}
