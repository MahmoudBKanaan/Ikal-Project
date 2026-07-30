package com.ikal.ops.security.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.domain.Role;
import com.ikal.ops.security.domain.RoleStatus;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.UpdateRoleRequest;
import com.ikal.ops.security.repository.RoleRepository;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Production RBAC role administration scoped to the authenticated user's Ikal company. */
@Service
@Transactional(readOnly = true)
public class RoleService {

    private final CurrentUserResolver currentUserResolver;
    private final RoleRepository roleRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;

    public RoleService(
            CurrentUserResolver currentUserResolver,
            RoleRepository roleRepository,
            PermissionService permissionService,
            AuditService auditService) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.roleRepository = Objects.requireNonNull(roleRepository, "roleRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    public List<RoleResponse> getRoles() {
        CurrentUser actor = currentUserResolver.currentUser();
        return roleRepository.searchAccessible(actor.ikalCompanyId(), null).stream()
                .map(RoleService::toResponse)
                .toList();
    }

    @Transactional
    public RoleResponse createRole(CreateRoleRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireRoleManage(actor);
        if (!actor.ikalCompanyId().equals(request.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("role");
        }

        String code = normalizeCode(request.code());
        if (roleRepository.findByIkalCompanyIdAndCode(actor.ikalCompanyId(), code).isPresent()) {
            throw BusinessRuleException.duplicateCode();
        }

        Role role = new Role(actor.ikalCompanyId(), code, request.nameEn().trim(), request.nameAr());
        Role saved = roleRepository.save(role);
        auditService.recordRoleChange(null, saved.getId(), "role.created");
        return toResponse(saved);
    }

    /** Updates mutable role metadata and lifecycle within the authenticated Ikal company. */
    @Transactional
    public RoleResponse updateRole(UUID roleId, UpdateRoleRequest request) {
        Objects.requireNonNull(roleId, "roleId is required");
        Objects.requireNonNull(request, "request is required");
        if (request.nameEn() == null && request.nameAr() == null && request.status() == null) {
            throw new IllegalArgumentException("At least one role update field is required");
        }
        CurrentUser actor = currentUserResolver.currentUser();
        requireRoleManage(actor);
        Role role = roleRepository.findAccessibleById(roleId, actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("role"));

        if (request.nameEn() != null || request.nameAr() != null) {
            String nameEn = request.nameEn() == null ? role.getNameEn() : request.nameEn();
            String nameAr = request.nameAr() == null ? role.getNameAr() : request.nameAr();
            role.rename(nameEn, nameAr);
        }
        if (request.status() == RoleStatus.ACTIVE) role.activate();
        if (request.status() == RoleStatus.INACTIVE) {
            if (request.statusReason() == null || request.statusReason().isBlank()) {
                throw new IllegalArgumentException("statusReason is required when deactivating a role");
            }
            role.deactivate(request.statusReason());
        }
        Role saved = roleRepository.save(role);
        auditService.recordRoleChange(null, saved.getId(), "role.updated");
        return toResponse(saved);
    }

    private void requireRoleManage(CurrentUser actor) {
        permissionService.require(
                actor, "security.role.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
    }

    private static String normalizeCode(String code) {
        return Objects.requireNonNull(code, "code is required").trim().toLowerCase(Locale.ROOT);
    }

    private static RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getId(), role.getIkalCompanyId(), role.getCode(), role.getNameEn(),
                role.getNameAr(), role.getStatus());
    }
}
