package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.platformorder.dto.ExternalOrderProcessingResult;
import com.ikal.ops.platformorder.dto.PlatformPayloadIngestionResult;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.ikal.ops.security.UserPermissionQueryService;
import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class PlatformOrderAccessTest {
    @Mock PlatformOrderPayloadRepository repository;
    @Mock UserPermissionQueryService permissionQuery;
    @Mock AuditService auditService;

    @Test
    void ordinaryIntegrationReadPermissionCannotReadRawPlatformPayload() {
        CurrentUser user = user(Set.of("integration.provider.read"));

        assertThatThrownBy(() -> service().read(UUID.randomUUID(), user))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessageContaining(DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ);
        verify(repository, never()).findRestrictedRawPayloadByIdAndCompanyId(
                org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.any());
        verify(auditService).recordPermissionDenied(user,
                DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void systemAdminPermissionDoesNotImplicitlyGrantRawPayloadRead() {
        CurrentUser user = user(Set.of("system.admin", "integration.provider.read"));

        assertThatThrownBy(() -> service().read(UUID.randomUUID(), user))
                .isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).findRestrictedRawPayloadByIdAndCompanyId(
                org.mockito.ArgumentMatchers.any(),org.mockito.ArgumentMatchers.any());
    }

    @Test
    void explicitPermissionAndCompanyBoundaryAllowAuditedRead() {
        UUID payloadId = UUID.randomUUID();
        CurrentUser user = user(Set.of(DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ));
        when(repository.findRestrictedRawPayloadByIdAndCompanyId(payloadId,user.ikalCompanyId()))
                .thenReturn(Optional.of("{\"order\":\"١٢٣\"}"));

        assertThat(service().read(payloadId, user)).isEqualTo("{\"order\":\"١٢٣\"}");

        verify(auditService).recordSensitiveRead("platform_order_payload", payloadId);
    }

    @Test
    void normalProcessingResultsCanNeverCarryRawPayloadContent() {
        assertThat(componentNames(PlatformPayloadIngestionResult.class))
                .containsExactlyInAnyOrder("payloadId", "orderId", "status", "duplicate")
                .doesNotContain("rawPayloadJson", "payloadJson", "credentialSecretRef");
        assertThat(componentNames(ExternalOrderProcessingResult.class))
                .containsExactlyInAnyOrder("payloadId", "orderId", "status", "duplicate")
                .doesNotContain("rawPayloadJson", "payloadJson", "credentialSecretRef");
    }

    private DefaultRestrictedRawPayloadReadService service() {
        PermissionService permissions = new PermissionService(permissionQuery, auditService);
        return new DefaultRestrictedRawPayloadReadService(repository, permissions, auditService);
    }

    private static CurrentUser user(Set<String> permissions) {
        UUID companyId = UUID.randomUUID();
        return new CurrentUser(UUID.randomUUID(), companyId, "subject", permissions,
                Set.of(ResolvedScope.of(ScopeType.IKAL_COMPANY, companyId)));
    }

    private static java.util.List<String> componentNames(Class<?> recordType) {
        return Arrays.stream(recordType.getRecordComponents()).map(RecordComponent::getName).toList();
    }
}
