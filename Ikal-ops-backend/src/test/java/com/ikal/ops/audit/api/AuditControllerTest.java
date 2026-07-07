package com.ikal.ops.audit.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.dto.AuditEventResponse;
import com.ikal.ops.audit.dto.AuditSearchRequest;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.dto.SecurityEventSearchRequest;
import com.ikal.ops.audit.service.AuditQueryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class AuditControllerTest {

    @Mock
    private AuditQueryService auditQueryService;

    @Mock
    private AuditService auditService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuditController(auditQueryService, auditService))
                .build();
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    }

    @Test
    void searchesAuditEventsThroughQueryService() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        AuditSearchRequest request = new AuditSearchRequest(companyId, null, null, "audit.export", null, null, null, null, null, null, null);
        when(auditQueryService.searchAuditEvents(any(AuditSearchRequest.class)))
                .thenReturn(List.of(auditEvent(eventId, companyId)));

        mockMvc.perform(post("/api/v1/audit/events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data[0].action").value("audit.export"));

        verify(auditQueryService).searchAuditEvents(any(AuditSearchRequest.class));
        verify(auditService).recordSensitiveRead("audit_event_search", null);
    }

    @Test
    void getsAuditEventThroughQueryService() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(auditQueryService.getAuditEvent(eventId)).thenReturn(Optional.of(auditEvent(eventId, companyId)));

        mockMvc.perform(get("/api/v1/audit/events/{id}", eventId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(eventId.toString()))
                .andExpect(jsonPath("$.data.action").value("audit.export"));

        verify(auditQueryService).getAuditEvent(eventId);
        verify(auditService).recordSensitiveRead("audit_event", eventId);
    }

    @Test
    void searchesSecurityEventsThroughQueryService() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(companyId, null, "auth.login.failed", null, null, true, null, null, null, null);
        when(auditQueryService.searchSecurityEvents(any(SecurityEventSearchRequest.class)))
                .thenReturn(List.of(securityEvent(eventId, companyId)));

        mockMvc.perform(post("/api/v1/audit/security-events/search")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$.data[0].eventType").value("auth.login.failed"));

        verify(auditQueryService).searchSecurityEvents(any(SecurityEventSearchRequest.class));
        verify(auditService).recordSensitiveRead("security_event_search", null);
    }

    private static AuditEventResponse auditEvent(UUID eventId, UUID companyId) {
        return new AuditEventResponse(
                eventId,
                companyId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "audit.export",
                "report",
                UUID.randomUUID(),
                "10.0.0.1",
                "Ikal Web/1.0",
                UUID.randomUUID(),
                "{\"format\":\"csv\"}",
                Instant.parse("2026-06-30T12:00:00Z"));
    }

    private static SecurityEventResponse securityEvent(UUID eventId, UUID companyId) {
        return new SecurityEventResponse(
                eventId,
                companyId,
                UUID.randomUUID(),
                "auth.login.failed",
                "high",
                "10.0.0.1",
                "Ikal Web/1.0",
                UUID.randomUUID(),
                Instant.parse("2026-06-30T12:00:00Z"),
                null,
                null);
    }
}
