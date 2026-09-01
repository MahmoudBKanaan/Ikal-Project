package com.ikal.ops.audit.api;

import static org.assertj.core.api.Assertions.assertThat;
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
import com.ikal.ops.audit.service.SecurityEventResolutionService;
import com.ikal.ops.analytics.dto.ReportExportResponse;
import com.ikal.ops.analytics.service.ReportExportService;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.CurrentUser;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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

    @Mock
    private SecurityEventResolutionService securityEventResolutionService;

    @Mock
    private ReportExportService reportExportService;

    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new AuditController(
                        auditQueryService, auditService, securityEventResolutionService,
                        reportExportService))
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

        mockMvc.perform(get("/api/v1/audit/events")
                        .param("ikalCompanyId", companyId.toString())
                        .param("action", "audit.export"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$.data[0].ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data[0].action").value("audit.export"));

        verify(auditQueryService).searchAuditEvents(any(AuditSearchRequest.class));
        verify(auditService).recordSensitiveRead("audit_event_search", null);
    }

    @Test
    void listsAuditEventsThroughGetEndpointWithBoundedFilters() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        when(auditQueryService.searchAuditEvents(any(AuditSearchRequest.class)))
                .thenReturn(List.of(auditEvent(eventId, companyId)));

        mockMvc.perform(get("/api/v1/audit/events")
                        .param("ikalCompanyId", companyId.toString())
                        .param("legalEntityId", legalEntityId.toString())
                        .param("brandId", brandId.toString())
                        .param("actorUserId", actorUserId.toString())
                        .param("action", " audit.bulk_export ")
                        .param("resourceType", " BULK_EXPORT ")
                        .param("correlationId", " upstream-chain-9 ")
                        .param("createdFrom", "2026-06-01T00:00:00Z")
                        .param("createdTo", "2026-06-30T23:59:59Z")
                        .param("limit", "25")
                        .param("offset", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(eventId.toString()));

        ArgumentCaptor<AuditSearchRequest> captor = ArgumentCaptor.forClass(AuditSearchRequest.class);
        verify(auditQueryService).searchAuditEvents(captor.capture());
        assertThat(captor.getValue().ikalCompanyId()).isEqualTo(companyId);
        assertThat(captor.getValue().legalEntityId()).isEqualTo(legalEntityId);
        assertThat(captor.getValue().brandId()).isEqualTo(brandId);
        assertThat(captor.getValue().actorUserId()).isEqualTo(actorUserId);
        assertThat(captor.getValue().action()).isEqualTo("audit.bulk_export");
        assertThat(captor.getValue().resourceType()).isEqualTo("BULK_EXPORT");
        assertThat(captor.getValue().correlationId()).isEqualTo("upstream-chain-9");
        assertThat(captor.getValue().createdFrom()).isEqualTo(Instant.parse("2026-06-01T00:00:00Z"));
        assertThat(captor.getValue().createdTo()).isEqualTo(Instant.parse("2026-06-30T23:59:59Z"));
        assertThat(captor.getValue().limit()).isEqualTo(25);
        assertThat(captor.getValue().offset()).isEqualTo(50);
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
    void createsBoundedAuditExportWithDedicatedPermissionAndIdempotency() {
        UUID companyId = UUID.randomUUID();
        CurrentUser currentUser = new CurrentUser(
                UUID.randomUUID(), companyId, "subject",
                Set.of("audit.read", "audit.export"), Set.of());
        AuditSearchRequest request = new AuditSearchRequest(
                companyId, null, null, null, "audit.bulk_export", null,
                null, null, null, null, null, 100, 0);
        ReportExportResponse created = new ReportExportResponse(
                UUID.randomUUID(), "audit-events", "READY", 1, UUID.randomUUID(),
                "audit.csv", "text/csv", 64, null, null,
                Instant.parse("2026-06-30T12:00:00Z"),
                Instant.parse("2026-06-30T12:00:00Z"),
                Instant.parse("2026-06-30T13:00:00Z"));
        when(auditQueryService.searchAuditEvents(request))
                .thenReturn(List.of(auditEvent(UUID.randomUUID(), companyId)));
        when(reportExportService.create(
                "audit-events", 1, "audit.export", "audit-export-key", currentUser))
                .thenReturn(created);

        ApiResponse<ReportExportResponse> response = new AuditController(
                auditQueryService, auditService, securityEventResolutionService,
                reportExportService).exportAuditEvents(
                currentUser, "audit-export-key", request);

        assertThat(response.data()).isEqualTo(created);
        verify(auditService).recordSensitiveRead("audit_event_export", null);
        verify(reportExportService).create(
                "audit-events", 1, "audit.export", "audit-export-key", currentUser);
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

    @Test
    void listsSecurityEventsThroughGetEndpointWithBoundedFilters() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        when(auditQueryService.searchSecurityEvents(any(SecurityEventSearchRequest.class)))
                .thenReturn(List.of(securityEvent(eventId, companyId)));

        mockMvc.perform(get("/api/v1/audit/security-events")
                        .param("ikalCompanyId", companyId.toString())
                        .param("actorUserId", actorUserId.toString())
                        .param("eventType", " auth.login.failed ")
                        .param("riskLevel", " high ")
                        .param("status", " resolved ")
                        .param("requestId", requestId.toString())
                        .param("unresolvedOnly", "false")
                        .param("createdFrom", "2026-06-01T00:00:00Z")
                        .param("createdTo", "2026-06-30T23:59:59Z")
                        .param("limit", "20")
                        .param("offset", "40"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(eventId.toString()))
                .andExpect(jsonPath("$.data[0].eventType").value("auth.login.failed"));

        ArgumentCaptor<SecurityEventSearchRequest> captor =
                ArgumentCaptor.forClass(SecurityEventSearchRequest.class);
        verify(auditQueryService).searchSecurityEvents(captor.capture());
        assertThat(captor.getValue().ikalCompanyId()).isEqualTo(companyId);
        assertThat(captor.getValue().actorUserId()).isEqualTo(actorUserId);
        assertThat(captor.getValue().eventType()).isEqualTo("auth.login.failed");
        assertThat(captor.getValue().riskLevel()).isEqualTo("high");
        assertThat(captor.getValue().status()).isEqualTo("RESOLVED");
        assertThat(captor.getValue().requestId()).isEqualTo(requestId);
        assertThat(captor.getValue().unresolvedOnly()).isFalse();
        assertThat(captor.getValue().createdFrom()).isEqualTo(Instant.parse("2026-06-01T00:00:00Z"));
        assertThat(captor.getValue().createdTo()).isEqualTo(Instant.parse("2026-06-30T23:59:59Z"));
        assertThat(captor.getValue().limit()).isEqualTo(20);
        assertThat(captor.getValue().offset()).isEqualTo(40);
        verify(auditService).recordSensitiveRead("security_event_search", null);
    }

    @Test
    void resolvesSecurityEventThroughControlledService() {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        CurrentUser currentUser = new CurrentUser(
                UUID.randomUUID(), companyId, "subject", Set.of("audit.security_event.resolve"), Set.of());
        SecurityEventResponse resolved = new SecurityEventResponse(
                eventId, companyId, null, "auth.login.failed", "high", null, null, null,
                Instant.parse("2026-06-30T12:00:00Z"), Instant.parse("2026-06-30T12:05:00Z"),
                currentUser.userId());
        when(securityEventResolutionService.resolve(eventId, "Reviewed and contained", currentUser)).thenReturn(resolved);

        ApiResponse<SecurityEventResponse> response = new AuditController(
                auditQueryService, auditService, securityEventResolutionService)
                .resolveSecurityEvent(eventId,
                        new com.ikal.ops.audit.dto.ResolveSecurityEventRequest("Reviewed and contained"),
                        currentUser);

        assertThat(response.data()).isEqualTo(resolved);
        verify(securityEventResolutionService).resolve(eventId, "Reviewed and contained", currentUser);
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
