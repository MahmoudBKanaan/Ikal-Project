package com.ikal.ops.security;

import com.ikal.ops.audit.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.http.HttpMethod;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** Audits authorization failures that occur before a sensitive controller can execute. */
@Component
public class AuditingAccessDeniedHandler implements AccessDeniedHandler {
    private final CurrentUserResolver currentUserResolver;
    private final AuditService auditService;

    public AuditingAccessDeniedHandler(CurrentUserResolver currentUserResolver, AuditService auditService) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver);
        this.auditService = Objects.requireNonNull(auditService);
    }

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException) throws IOException {
        String requiredPermission = requiredPermission(request.getMethod(), request.getRequestURI());
        try {
            CurrentUser currentUser = currentUserResolver.currentUser();
            auditService.recordPermissionDenied(
                    currentUser,
                    requiredPermission,
                    RequiredScope.ikalCompany(currentUser.ikalCompanyId()));
        } catch (RuntimeException resolutionOrAuditFailure) {
            // Authorization response must remain safe even when actor enrichment is unavailable.
        }
        response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
    }

    static String requiredPermission(String method, String path) {
        if (path == null) return "endpoint.access";
        if (path.equals("/api/v1/security/users") && HttpMethod.GET.matches(method)) return "security.user.read";
        if (path.startsWith("/api/v1/security/users/") && path.endsWith("/scopes")) {
            return "security.scope.manage";
        }
        if (path.startsWith("/api/v1/security/users") || path.equals("/api/v1/security/internal-users")) {
            return "security.user.manage";
        }
        if (path.equals("/api/v1/security/permissions")) return "security.permission.read";
        if (path.equals("/api/v1/security/roles") && HttpMethod.GET.matches(method)) return "security.role.read";
        if (path.startsWith("/api/v1/security/roles")) return "security.role.manage";
        if (path.startsWith("/api/v1/audit/security-events/") && path.endsWith("/resolve")) {
            return "audit.security_event.resolve";
        }
        if (path.startsWith("/api/v1/audit/security-events")) return "audit.security.read";
        if (path.startsWith("/api/v1/audit/")) return "audit.read";
        if (path.equals("/api/v1/ikal/company") && HttpMethod.GET.matches(method)) {
            return "organization.company.read";
        }
        if (path.equals("/api/v1/ikal/company") && HttpMethod.PATCH.matches(method)) {
            return "organization.company.manage";
        }
        return "endpoint.access";
    }
}
