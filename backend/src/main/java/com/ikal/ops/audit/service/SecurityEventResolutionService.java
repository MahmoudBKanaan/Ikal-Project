package com.ikal.ops.audit.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.audit.domain.SecurityEvent;
import com.ikal.ops.audit.dto.SecurityEventResponse;
import com.ikal.ops.audit.repository.SecurityEventRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.AppUser;
import com.ikal.ops.security.repository.AppUserRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecurityEventResolutionService {

    public static final String RESOLVE_PERMISSION = "audit.security_event.resolve";

    private final SecurityEventRepository repository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final AppUserRepository userRepository;

    public SecurityEventResolutionService(
            SecurityEventRepository repository,
            PermissionService permissionService,
            AuditService auditService,
            AppUserRepository userRepository) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.userRepository = Objects.requireNonNull(userRepository, "userRepository is required");
    }

    @Transactional
    public SecurityEventResponse resolve(UUID securityEventId, String reason, CurrentUser currentUser) {
        Objects.requireNonNull(securityEventId, "securityEventId is required");
        Objects.requireNonNull(currentUser, "currentUser is required");

        permissionService.require(
                currentUser,
                RESOLVE_PERMISSION,
                RequiredScope.ikalCompany(currentUser.ikalCompanyId()));

        SecurityEvent event = repository.findByIdAndIkalCompanyId(
                        securityEventId, currentUser.ikalCompanyId())
                .orElseThrow(() -> new IllegalArgumentException("Security event not found"));

        event.markResolved(currentUser.userId(), reason);
        SecurityEvent saved = repository.save(event);
        auditService.record(new AuditCommand(
                currentUser.ikalCompanyId(),
                null,
                currentUser.userId(),
                "security.event.resolved",
                "SECURITY_EVENT",
                saved.getId(),
                "{\"securityEventId\":\"" + saved.getId() + "\",\"reason\":\""
                        + jsonEscape(saved.getResolutionReason()) + "\"}"));
        return toResponse(saved);
    }

    private SecurityEventResponse toResponse(SecurityEvent event) {
        UserIdentity actor = userIdentity(event.getActorUserId(), event.getIkalCompanyId());
        UserIdentity resolver = userIdentity(event.getResolvedBy(), event.getIkalCompanyId());
        return new SecurityEventResponse(
                event.getId(),
                event.getIkalCompanyId(),
                event.getActorUserId(),
                event.getEventType(),
                event.getRiskLevel(),
                event.getIpAddress(),
                event.getUserAgent(),
                event.getRequestId(),
                event.getDetailsJson(),
                event.getCreatedAt(),
                event.getResolvedAt(),
                event.getResolvedBy(),
                event.getResolutionReason(),
                actor.displayName(),
                actor.email(),
                resolver.displayName(),
                resolver.email());
    }

    private UserIdentity userIdentity(UUID userId, UUID companyId) {
        if (userId == null) {
            return UserIdentity.EMPTY;
        }
        return userRepository.findAccessibleById(userId, companyId)
                .map(UserIdentity::from)
                .orElse(UserIdentity.EMPTY);
    }

    private record UserIdentity(String displayName, String email) {
        private static final UserIdentity EMPTY = new UserIdentity(null, null);

        private static UserIdentity from(AppUser user) {
            return new UserIdentity(user.getDisplayName(), user.getEmail());
        }
    }

    private static String jsonEscape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\r", "\\r").replace("\n", "\\n");
    }
}
