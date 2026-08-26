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
import com.ikal.ops.security.domain.RolePermission;
import com.ikal.ops.security.domain.Permission;
import com.ikal.ops.security.dto.PermissionResponse;
import com.ikal.ops.security.dto.RoleDetailResponse;
import com.ikal.ops.security.dto.CreateRoleRequest;
import com.ikal.ops.security.dto.RoleResponse;
import com.ikal.ops.security.dto.UpdateRoleRequest;
import com.ikal.ops.security.repository.RoleRepository;
import com.ikal.ops.security.repository.RolePermissionRepository;
import com.ikal.ops.security.repository.PermissionRepository;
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
    private final RolePermissionRepository rolePermissionRepository;
    private final PermissionRepository permissionRepository;

    @org.springframework.beans.factory.annotation.Autowired
    public RoleService(
            CurrentUserResolver currentUserResolver,
            RoleRepository roleRepository,
            PermissionService permissionService,
            AuditService auditService,
            RolePermissionRepository rolePermissionRepository,
            PermissionRepository permissionRepository) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver, "currentUserResolver is required");
        this.roleRepository = Objects.requireNonNull(roleRepository, "roleRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.rolePermissionRepository = Objects.requireNonNull(rolePermissionRepository);
        this.permissionRepository = Objects.requireNonNull(permissionRepository);
    }

    RoleService(CurrentUserResolver currentUserResolver, RoleRepository roleRepository,
            PermissionService permissionService, AuditService auditService) {
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver);
        this.roleRepository = Objects.requireNonNull(roleRepository);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.auditService = Objects.requireNonNull(auditService);
        this.rolePermissionRepository = null;
        this.permissionRepository = null;
    }

    public List<RoleResponse> getRoles() {
        CurrentUser actor = currentUserResolver.currentUser();
        return roleRepository.searchAccessible(actor.ikalCompanyId(), null).stream()
                .map(RoleService::toResponse)
                .toList();
    }

    public RoleDetailResponse getRole(UUID roleId) {
        CurrentUser actor = currentUserResolver.currentUser();
        Role role = accessibleRole(roleId, actor);
        List<PermissionResponse> assigned = rolePermissions().findByRoleId(roleId).stream()
                .map(RolePermission::getPermissionId)
                .map(id -> permissions().findById(id)
                        .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("permission")))
                .map(RoleService::toPermissionResponse)
                .sorted(java.util.Comparator.comparing(PermissionResponse::code)).toList();
        return new RoleDetailResponse(role.getId(), role.getIkalCompanyId(), role.getCode(),
                role.getNameEn(), role.getNameAr(), role.getStatus(), assigned);
    }

    @Transactional
    public RoleDetailResponse assignPermission(UUID roleId, UUID permissionId) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireRoleManage(actor);
        Role role = accessibleRole(roleId, actor);
        Permission permission = permissions().findById(permissionId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("permission"));
        com.ikal.ops.security.policy.TechnicalRolePrivilegePolicy.rejectUnrelatedHrFinance(role, permission);
        if (!rolePermissions().existsByRoleIdAndPermissionId(roleId, permissionId)) {
            rolePermissions().save(new RolePermission(roleId, permissionId));
            auditService.recordRoleChange(null, roleId, "role.permission.assigned");
        }
        return getRole(roleId);
    }

    @Transactional
    public RoleDetailResponse removePermission(UUID roleId, UUID permissionId) {
        CurrentUser actor = currentUserResolver.currentUser();
        requireRoleManage(actor);
        accessibleRole(roleId, actor);
        if (!rolePermissions().existsByRoleIdAndPermissionId(roleId, permissionId)) {
            throw NotFoundOrAccessDeniedException.forResource("role permission");
        }
        rolePermissions().deleteByRoleIdAndPermissionId(roleId, permissionId);
        auditService.recordRoleChange(null, roleId, "role.permission.removed");
        return getRole(roleId);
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

    /** Canonical KB §61.12 activate; idempotent when the role is already ACTIVE. */
    @Transactional
    public RoleResponse activateRole(UUID roleId) {
        Objects.requireNonNull(roleId, "roleId is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireRoleManage(actor);
        Role role = accessibleRole(roleId, actor);
        if (role.getStatus() != RoleStatus.ACTIVE) {
            role.activate();
            role = roleRepository.save(role);
            auditService.recordRoleChange(null, role.getId(), "role.activated");
        }
        return toResponse(role);
    }

    /** Canonical KB §61.12 deactivate; idempotent when the role is already INACTIVE. */
    @Transactional
    public RoleResponse deactivateRole(UUID roleId) {
        Objects.requireNonNull(roleId, "roleId is required");
        CurrentUser actor = currentUserResolver.currentUser();
        requireRoleManage(actor);
        Role role = accessibleRole(roleId, actor);
        if (role.getStatus() != RoleStatus.INACTIVE) {
            role.deactivate("role.deactivated");
            role = roleRepository.save(role);
            auditService.recordRoleChange(null, role.getId(), "role.deactivated");
        }
        return toResponse(role);
    }

    private void requireRoleManage(CurrentUser actor) {
        permissionService.require(
                actor, "security.role.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
    }

    private Role accessibleRole(UUID roleId, CurrentUser actor) {
        return roleRepository.findAccessibleById(roleId, actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("role"));
    }

    private RolePermissionRepository rolePermissions() {
        if (rolePermissionRepository == null) throw new IllegalStateException("Role permission repository unavailable");
        return rolePermissionRepository;
    }

    private PermissionRepository permissions() {
        if (permissionRepository == null) throw new IllegalStateException("Permission repository unavailable");
        return permissionRepository;
    }

    private static PermissionResponse toPermissionResponse(Permission permission) {
        return new PermissionResponse(permission.getId(), permission.getCode(), permission.getDomain(),
                permission.getResource(), permission.getAction(), permission.getDescriptionEn(),
                permission.getDescriptionAr());
    }

    private static String normalizeCode(String code) {
        return Objects.requireNonNull(code, "code is required").trim().toLowerCase(Locale.ROOT);
    }

    private static RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getId(), role.getIkalCompanyId(), role.getCode(), role.getNameEn(),
                role.getNameAr(), role.getStatus());
    }
}
