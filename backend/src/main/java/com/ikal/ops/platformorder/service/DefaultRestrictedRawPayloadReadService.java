package com.ikal.ops.platformorder.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultRestrictedRawPayloadReadService implements RestrictedRawPayloadReadService {
    public static final String RAW_PAYLOAD_READ = "integration.payload.raw.read";

    private final PlatformOrderPayloadRepository repository;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public DefaultRestrictedRawPayloadReadService(PlatformOrderPayloadRepository repository,
            PermissionService permissionService, AuditService auditService) {
        this.repository = Objects.requireNonNull(repository, "repository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public String read(UUID payloadId, CurrentUser user) {
        UUID requiredId = Objects.requireNonNull(payloadId, "payloadId is required");
        CurrentUser requiredUser = Objects.requireNonNull(user, "user is required");
        permissionService.require(requiredUser, RAW_PAYLOAD_READ,
                RequiredScope.ikalCompany(requiredUser.ikalCompanyId()));
        String raw = repository.findRestrictedRawPayloadByIdAndCompanyId(
                        requiredId, requiredUser.ikalCompanyId())
                .orElseThrow(() -> new NoSuchElementException("platform payload not found"));
        auditService.recordSensitiveRead("platform_order_payload", requiredId);
        return raw;
    }
}
