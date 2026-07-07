package com.ikal.ops.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.domain.AuditEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AuditServiceTest {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    @Mock
    private AuditEventRepository repository;

    @Mock
    private RequestContextProvider contextProvider;

    @Test
    void recordsCommandAndEnrichesEventFromRequestContext() {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID requestId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        RequestContext context = RequestContext
                .forUser(requestId, "en", " 10.0.0.1 ", " Ikal Web/1.0 ", user)
                .withLegalEntity(legalEntityId);
        AuditService service = serviceWithContext(context);

        service.record(AuditCommand.of(null, null, null, " orders.order.read ", " order ", resourceId)
                .withDetails(" {\"reason\":\"sensitive_read\"} "));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("orders.order.read");
        assertThat(event.getResourceType()).isEqualTo("order");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
        assertThat(event.getIpAddress()).isEqualTo("10.0.0.1");
        assertThat(event.getUserAgent()).isEqualTo("Ikal Web/1.0");
        assertThat(event.getRequestId()).isEqualTo(requestId);
        assertThat(event.getDetailsJson()).isEqualTo("{\"reason\":\"sensitive_read\"}");
    }

    @Test
    void recordsPermissionDeniedWithUserScopeAndJsonDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithoutContext();

        service.recordPermissionDenied(user, "orders.order.create", RequiredScope.outlet(outletId));

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isNull();
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("security.permission.denied");
        assertThat(event.getResourceType()).isEqualTo("OUTLET");
        assertThat(event.getResourceId()).isEqualTo(outletId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "orders.order.create")
                .containsEntry("scopeType", "OUTLET")
                .containsEntry("scopeId", outletId.toString())
                .containsEntry("actorPresent", "true");
    }

    @Test
    void recordsPermissionDeniedWithFallbackContextWhenUserOrScopeIsMissing() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        RequestContext context = RequestContext
                .forUser(UUID.randomUUID(), "en", user)
                .withLegalEntity(legalEntityId);
        AuditService service = serviceWithContext(context);

        service.recordPermissionDenied(null, null, null);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getLegalEntityId()).isEqualTo(legalEntityId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("security.permission.denied");
        assertThat(event.getResourceType()).isEqualTo("UNKNOWN");
        assertThat(event.getResourceId()).isNull();

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("permissionCode", "<none>")
                .containsEntry("scopeType", "UNKNOWN")
                .containsEntry("scopeId", "<none>")
                .containsEntry("actorPresent", "true");
    }

    @Test
    void recordsSensitiveWriteForCurrentUserContext() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordSensitiveWrite("payroll_run", resourceId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.sensitive.write");
        assertThat(event.getResourceType()).isEqualTo("payroll_run");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
    }

    @Test
    void recordsSensitiveReadForCurrentUserContext() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordSensitiveRead("employee_sensitive_profile", resourceId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.sensitive.read");
        assertThat(event.getResourceType()).isEqualTo("employee_sensitive_profile");
        assertThat(event.getResourceId()).isEqualTo(resourceId);
    }

    @Test
    void recordsExportForCurrentUserContext() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID exportId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordExport("crm_customer_export", exportId);

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.export");
        assertThat(event.getResourceType()).isEqualTo("crm_customer_export");
        assertThat(event.getResourceId()).isEqualTo(exportId);
    }

    @Test
    void recordsIntegrationActionDetails() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordIntegrationAction("zatca", resourceId, "retry_submission");

        AuditEvent event = capturedEvent();
        assertThat(event.getAction()).isEqualTo("audit.integration.action");
        assertThat(event.getResourceType()).isEqualTo("zatca");
        assertThat(event.getResourceId()).isEqualTo(resourceId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("integrationName", "zatca")
                .containsEntry("integrationAction", "retry_submission");
    }

    @Test
    void recordsIntegrationActionWithFallbackDetailsWhenInputIsBlank() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        CurrentUser user = currentUser(userId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordIntegrationAction(" ", null, " ");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(userId);
        assertThat(event.getAction()).isEqualTo("audit.integration.action");
        assertThat(event.getResourceType()).isEqualTo("integration");
        assertThat(event.getResourceId()).isNull();

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("integrationName", "integration")
                .containsEntry("integrationAction", "<none>");
    }

    @Test
    void recordsRoleChangeForCurrentUserContext() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID roleId = UUID.randomUUID();
        CurrentUser user = currentUser(actorUserId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordRoleChange(targetUserId, roleId, "user.role.assigned");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.role.changed");
        assertThat(event.getResourceType()).isEqualTo("ROLE");
        assertThat(event.getResourceId()).isEqualTo(roleId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changeType", "user.role.assigned")
                .containsEntry("roleId", roleId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
    }

    @Test
    void recordsScopeChangeForCurrentUserContext() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID actorUserId = UUID.randomUUID();
        UUID targetUserId = UUID.randomUUID();
        UUID accessScopeId = UUID.randomUUID();
        CurrentUser user = currentUser(actorUserId, companyId);
        AuditService service = serviceWithContext(RequestContext.forUser(UUID.randomUUID(), "en", user));

        service.recordScopeChange(targetUserId, accessScopeId, "user.scope.assigned");

        AuditEvent event = capturedEvent();
        assertThat(event.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(event.getActorUserId()).isEqualTo(actorUserId);
        assertThat(event.getAction()).isEqualTo("security.scope.changed");
        assertThat(event.getResourceType()).isEqualTo("ACCESS_SCOPE");
        assertThat(event.getResourceId()).isEqualTo(accessScopeId);

        Map<String, String> details = OBJECT_MAPPER.readValue(event.getDetailsJson(), new TypeReference<>() {
        });
        assertThat(details)
                .containsEntry("changeType", "user.scope.assigned")
                .containsEntry("accessScopeId", accessScopeId.toString())
                .containsEntry("targetUserId", targetUserId.toString());
    }

    private AuditService serviceWithContext(RequestContext context) {
        when(contextProvider.current()).thenReturn(Optional.of(context));
        return new AuditService(repository, contextProvider);
    }

    private AuditService serviceWithoutContext() {
        when(contextProvider.current()).thenReturn(Optional.empty());
        return new AuditService(repository, contextProvider);
    }

    private AuditEvent capturedEvent() {
        ArgumentCaptor<AuditEvent> captor = ArgumentCaptor.forClass(AuditEvent.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    private static CurrentUser currentUser(UUID userId, UUID companyId) {
        return new CurrentUser(
                userId,
                companyId,
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of(ResolvedScope.of(ScopeType.OUTLET, UUID.randomUUID())));
    }
}
