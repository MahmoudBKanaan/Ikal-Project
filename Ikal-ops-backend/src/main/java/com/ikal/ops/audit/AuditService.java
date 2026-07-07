package com.ikal.ops.audit;

import com.ikal.ops.audit.domain.AuditEvent;
import com.ikal.ops.audit.repository.AuditEventRepository;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextProvider;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ScopeType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final AuditEventRepository repository;
    private final RequestContextProvider contextProvider;

    public AuditService(AuditEventRepository repository, RequestContextProvider contextProvider) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.contextProvider = Objects.requireNonNull(contextProvider, "contextProvider is required");
    }

    @Transactional
    public AuditEvent record(AuditCommand command) {
        Objects.requireNonNull(command, "command is required");
        Optional<RequestContext> context = contextProvider.current();

        AuditEvent event = new AuditEvent(
                command.ikalCompanyId() != null ? command.ikalCompanyId() : context.map(RequestContext::ikalCompanyId).orElse(null),
                command.legalEntityId() != null ? command.legalEntityId() : context.map(RequestContext::legalEntityId).orElse(null),
                resolveActorUserId(command, context),
                command.action(),
                command.resourceType(),
                command.resourceId());

        context.ifPresent(requestContext ->
                event.attachRequest(requestContext.ipAddress(), requestContext.userAgent(), requestContext.requestId()));
        event.attachDetails(command.detailsJson());

        return repository.save(event);
    }

    @Transactional
    public void recordPermissionDenied(CurrentUser user, String permissionCode, RequiredScope scope) {
        Optional<RequestContext> context = contextProvider.current();
        CurrentUser effectiveUser = user != null
                ? user
                : context.map(RequestContext::currentUser).orElse(null);

        Map<String, String> details = new LinkedHashMap<>();
        details.put("permissionCode", permissionCode == null || permissionCode.isBlank() ? "<none>" : permissionCode);
        details.put("scopeType", scope == null ? "UNKNOWN" : scope.type().name());
        details.put("scopeId", scope == null ? "<none>" : scope.resourceId().toString());
        details.put("actorPresent", Boolean.toString(effectiveUser != null));

        record(AuditCommand.of(
                        effectiveUser == null
                                ? context.map(RequestContext::ikalCompanyId).orElse(null)
                                : effectiveUser.ikalCompanyId(),
                        scope == null ? context.map(RequestContext::legalEntityId).orElse(null) : legalEntityId(scope),
                        effectiveUser == null ? null : effectiveUser.userId(),
                        "security.permission.denied",
                        scope == null ? "UNKNOWN" : scope.type().name(),
                        scope == null ? null : scope.resourceId())
                .withDetails(jsonDetails(details)));
    }

    @Transactional
    public AuditEvent recordSensitiveRead(String resourceType, UUID resourceId) {
        return recordForCurrentUser("audit.sensitive.read", resourceType, resourceId, null);
    }

    @Transactional
    public AuditEvent recordSensitiveWrite(String resourceType, UUID resourceId) {
        return recordForCurrentUser("audit.sensitive.write", resourceType, resourceId, null);
    }

    @Transactional
    public AuditEvent recordExport(String resourceType, UUID resourceId) {
        return recordForCurrentUser("audit.export", resourceType, resourceId, null);
    }

    @Transactional
    public AuditEvent recordRoleChange(UUID targetUserId, UUID roleId, String changeType) {
        Objects.requireNonNull(roleId, "roleId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", changeType == null || changeType.isBlank() ? "role.changed" : changeType);
        details.put("roleId", roleId.toString());
        details.put("targetUserId", targetUserId == null ? "<none>" : targetUserId.toString());
        return recordForCurrentUser("security.role.changed", "ROLE", roleId, jsonDetails(details));
    }

    @Transactional
    public AuditEvent recordScopeChange(UUID targetUserId, UUID accessScopeId, String changeType) {
        Objects.requireNonNull(accessScopeId, "accessScopeId is required");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("changeType", changeType == null || changeType.isBlank() ? "scope.changed" : changeType);
        details.put("accessScopeId", accessScopeId.toString());
        details.put("targetUserId", targetUserId == null ? "<none>" : targetUserId.toString());
        return recordForCurrentUser("security.scope.changed", "ACCESS_SCOPE", accessScopeId, jsonDetails(details));
    }

    @Transactional
    public AuditEvent recordIntegrationAction(String integrationName, UUID resourceId, String action) {
        String resolvedIntegrationName = textOrDefault(integrationName, "integration");
        String resolvedAction = textOrDefault(action, "<none>");
        Map<String, String> details = new LinkedHashMap<>();
        details.put("integrationName", resolvedIntegrationName);
        details.put("integrationAction", resolvedAction);
        return recordForCurrentUser(
                "audit.integration.action",
                resolvedIntegrationName,
                resourceId,
                jsonDetails(details));
    }

    private AuditEvent recordForCurrentUser(String action, String resourceType, UUID resourceId, String detailsJson) {
        Optional<RequestContext> context = contextProvider.current();
        CurrentUser user = context.map(RequestContext::currentUser).orElse(null);
        UUID ikalCompanyId = context.map(RequestContext::ikalCompanyId).orElse(user == null ? null : user.ikalCompanyId());
        UUID legalEntityId = context.map(RequestContext::legalEntityId).orElse(null);
        UUID actorUserId = user == null ? null : user.userId();

        return record(new AuditCommand(ikalCompanyId, legalEntityId, actorUserId, action, resourceType, resourceId, detailsJson));
    }

    private static UUID resolveActorUserId(AuditCommand command, Optional<RequestContext> context) {
        if (command.actorUserId() != null) {
            return command.actorUserId();
        }
        return context.map(RequestContext::currentUser).map(CurrentUser::userId).orElse(null);
    }

    private static UUID legalEntityId(RequiredScope scope) {
        return scope.type() == ScopeType.LEGAL_ENTITY ? scope.resourceId() : null;
    }

    private static String jsonDetails(Map<String, String> details) {
        Map<String, String> orderedDetails = new LinkedHashMap<>(details);
        try {
            return OBJECT_MAPPER.writeValueAsString(orderedDetails);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to serialize audit details", exception);
        }
    }

    private static String textOrDefault(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value.trim();
    }
}
