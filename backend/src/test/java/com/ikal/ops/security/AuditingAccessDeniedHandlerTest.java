package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class AuditingAccessDeniedHandlerTest {
    @Mock private CurrentUserResolver currentUserResolver;
    @Mock private AuditService auditService;

    @Test
    void auditsDeniedSensitiveEndpointWithActorPermissionAndCompanyScope() throws Exception {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), companyId, "subject", Set.of("security.user.read"), Set.of());
        when(currentUserResolver.currentUser()).thenReturn(user);
        MockHttpServletRequest request = new MockHttpServletRequest(
                "POST", "/api/v1/security/users/00000000-0000-0000-0000-000000000001/scopes");
        MockHttpServletResponse response = new MockHttpServletResponse();

        new AuditingAccessDeniedHandler(currentUserResolver, auditService)
                .handle(request, response, new AccessDeniedException("denied"));

        verify(auditService).recordPermissionDenied(
                user, "security.scope.manage", RequiredScope.ikalCompany(companyId));
        assertThat(response.getStatus()).isEqualTo(403);
        assertThat(response.getErrorMessage()).isEqualTo("Access denied");
    }

    @Test
    void mapsSensitiveEndpointFamiliesToTheirLeastPrivilegePermission() {
        assertThat(AuditingAccessDeniedHandler.requiredPermission("GET", "/api/v1/security/users"))
                .isEqualTo("security.user.read");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("PATCH", "/api/v1/security/roles/123"))
                .isEqualTo("security.role.manage");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("GET", "/api/v1/security/permissions"))
                .isEqualTo("security.permission.read");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("POST", "/api/v1/audit/events/search"))
                .isEqualTo("audit.read");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("GET", "/api/v1/audit/events"))
                .isEqualTo("audit.read");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("POST", "/api/v1/audit/security-events/search"))
                .isEqualTo("audit.security.read");
        assertThat(AuditingAccessDeniedHandler.requiredPermission(
                "POST", "/api/v1/audit/security-events/123/resolve"))
                .isEqualTo("audit.security_event.resolve");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("GET", "/api/v1/ikal/company"))
                .isEqualTo("organization.company.read");
        assertThat(AuditingAccessDeniedHandler.requiredPermission("PATCH", "/api/v1/ikal/company"))
                .isEqualTo("organization.company.manage");
    }

    @Test
    void stillReturnsForbiddenWhenActorResolutionFails() throws Exception {
        when(currentUserResolver.currentUser()).thenThrow(new AccessDeniedException("unavailable"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        new AuditingAccessDeniedHandler(currentUserResolver, auditService).handle(
                new MockHttpServletRequest("GET", "/api/v1/security/users"),
                response,
                new AccessDeniedException("denied"));

        assertThat(response.getStatus()).isEqualTo(403);
    }
}
