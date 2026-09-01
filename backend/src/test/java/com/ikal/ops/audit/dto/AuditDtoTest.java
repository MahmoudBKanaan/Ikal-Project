package com.ikal.ops.audit.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AuditDtoTest {

    private static final List<Class<?>> AUDIT_DTOS = List.of(
            AuditSearchRequest.class,
            SecurityEventSearchRequest.class,
            AuditEventResponse.class,
            SecurityEventResponse.class);

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void knowledgeBaseAuditDtosArePlainRecords() {
        assertThat(AUDIT_DTOS)
                .allSatisfy(dto -> {
                    assertThat(dto.isRecord()).isTrue();
                    assertThat(dto.getAnnotation(Entity.class)).isNull();
                    assertThat(dto.getRecordComponents()).isNotEmpty();
                });
    }

    @Test
    void auditSearchRequestNormalizesTextAndPaginationDefaults() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();

        AuditSearchRequest request = new AuditSearchRequest(
                companyId,
                null,
                brandId,
                null,
                " audit.export ",
                " report ",
                null,
                requestId,
                " upstream-chain-9 ",
                null,
                null,
                null,
                null);

        assertThat(request.ikalCompanyId()).isEqualTo(companyId);
        assertThat(request.brandId()).isEqualTo(brandId);
        assertThat(request.action()).isEqualTo("audit.export");
        assertThat(request.resourceType()).isEqualTo("report");
        assertThat(request.requestId()).isEqualTo(requestId);
        assertThat(request.correlationId()).isEqualTo("upstream-chain-9");
        assertThat(request.limit()).isEqualTo(50);
        assertThat(request.offset()).isZero();
    }

    @Test
    void securityEventSearchRequestNormalizesTextBooleanAndPaginationDefaults() {
        SecurityEventSearchRequest request = new SecurityEventSearchRequest(
                UUID.randomUUID(),
                null,
                " auth.login.failed ",
                " high ",
                null,
                null,
                null,
                null,
                100,
                null);

        assertThat(request.eventType()).isEqualTo("auth.login.failed");
        assertThat(request.riskLevel()).isEqualTo("high");
        assertThat(request.status()).isNull();
        assertThat(request.unresolvedOnly()).isFalse();
        assertThat(request.limit()).isEqualTo(100);
        assertThat(request.offset()).isZero();
    }

    @Test
    void securityEventSearchRequestValidatesStatusAndLegacyUnresolvedFilter() {
        SecurityEventSearchRequest resolved = new SecurityEventSearchRequest(
                null, null, null, null, " resolved ", null, false,
                null, null, null, null);

        assertThat(resolved.status()).isEqualTo("RESOLVED");
        assertThatThrownBy(() -> new SecurityEventSearchRequest(
                        null, null, null, null, "CLOSED", null, false,
                        null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("status must be OPEN or RESOLVED");
        assertThatThrownBy(() -> new SecurityEventSearchRequest(
                        null, null, null, null, "RESOLVED", null, true,
                        null, null, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("conflicts");
    }

    @Test
    void searchRequestsRejectInvalidPaginationAndDateRanges() {
        Instant from = Instant.parse("2026-06-30T12:00:00Z");
        Instant to = Instant.parse("2026-06-30T11:00:00Z");

        assertThatThrownBy(() -> new AuditSearchRequest(null, null, null, null, null, null, null, null, null, 0, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("limit must be greater than zero");
        assertThatThrownBy(() -> new AuditSearchRequest(
                        null, null, null, null, null, null, null, null, null, 101, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limit must not exceed maximum page size of 100");
        assertThatThrownBy(() -> new SecurityEventSearchRequest(
                        null, null, null, null, null, null, null, null, 101, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("limit must not exceed maximum page size of 100");
        assertThatThrownBy(() -> new AuditSearchRequest(null, null, null, null, null, null, null, null, null, null, -1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("offset must not be negative");
        assertThatThrownBy(() -> new AuditSearchRequest(null, null, null, null, null, null, null, from, to, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("createdFrom must be before or equal to createdTo");
        assertThatThrownBy(() -> new SecurityEventSearchRequest(null, null, null, null, null, null, from, to, null, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("createdFrom must be before or equal to createdTo");
    }

    @Test
    void responseDtosCarryAuditAndSecurityEventValues() throws Exception {
        UUID eventId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        UUID resolvedBy = UUID.randomUUID();
        Instant createdAt = Instant.parse("2026-06-30T12:00:00Z");
        Instant resolvedAt = Instant.parse("2026-06-30T12:05:00Z");

        AuditEventResponse auditEvent = new AuditEventResponse(
                eventId,
                companyId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "audit.export",
                "report",
                UUID.randomUUID(),
                "10.0.0.1",
                "Ikal Web/1.0",
                requestId,
                "{\"format\":\"csv\"}",
                createdAt);
        SecurityEventResponse securityEvent = new SecurityEventResponse(
                eventId,
                companyId,
                UUID.randomUUID(),
                "auth.login.failed",
                "high",
                "10.0.0.2",
                "Ikal Admin/1.0",
                requestId,
                "{\"attemptCount\":5}",
                createdAt,
                resolvedAt,
                resolvedBy,
                "Reviewed and contained",
                "Security Operator",
                "operator@ikal.test",
                "Security Analyst",
                "analyst@ikal.test");

        String auditJson = objectMapper.writeValueAsString(auditEvent);
        String securityJson = objectMapper.writeValueAsString(securityEvent);

        assertThat(auditJson)
                .contains("\"id\":\"" + eventId + "\"")
                .contains("\"action\":\"audit.export\"")
                .contains("\"correlationId\":\"" + requestId + "\"")
                .contains("\"detailsJson\":\"{\\\"format\\\":\\\"csv\\\"}\"");
        assertThat(securityJson)
                .contains("\"eventType\":\"auth.login.failed\"")
                .contains("\"riskLevel\":\"high\"")
                .contains("\"detailsJson\":\"{\\\"attemptCount\\\":5}\"")
                .contains("\"resolvedAt\":\"2026-06-30T12:05:00Z\"")
                .contains("\"resolvedBy\":\"" + resolvedBy + "\"")
                .contains("\"actorDisplayName\":\"Security Operator\"")
                .contains("\"actorEmail\":\"operator@ikal.test\"")
                .contains("\"resolverDisplayName\":\"Security Analyst\"")
                .contains("\"resolverEmail\":\"analyst@ikal.test\"");
    }
}
