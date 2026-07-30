package com.ikal.ops.organization.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.organization.dto.CompanyResponse;
import com.ikal.ops.organization.dto.CostCenterResponse;
import com.ikal.ops.organization.dto.CreateCostCenterRequest;
import com.ikal.ops.organization.dto.CreateDepartmentRequest;
import com.ikal.ops.organization.dto.DepartmentResponse;
import com.ikal.ops.organization.dto.UpdateCompanyRequest;
import com.ikal.ops.organization.dto.UpdateCostCenterRequest;
import com.ikal.ops.organization.dto.UpdateDepartmentRequest;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserResolver;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Tenant-scoped JDBC implementation for the organization tables that do not use JPA entities. */
@Service
public class JdbcOrganizationService implements OrganizationService {
    private static final String DEPARTMENT_READ = "organization.department.read";
    private static final String DEPARTMENT_MANAGE = "organization.department.manage";
    private static final String COST_CENTER_READ = "accounting.cost_center.read";
    private static final String COST_CENTER_MANAGE = "accounting.cost_center.manage";

    private final JdbcTemplate jdbc;
    private final CurrentUserResolver currentUserResolver;
    private final PermissionService permissionService;
    private final CompanyReadService companyReadService;
    private final CompanyUpdateService companyUpdateService;

    public JdbcOrganizationService(
            JdbcTemplate jdbc,
            CurrentUserResolver currentUserResolver,
            PermissionService permissionService,
            CompanyReadService companyReadService,
            CompanyUpdateService companyUpdateService) {
        this.jdbc = Objects.requireNonNull(jdbc);
        this.currentUserResolver = Objects.requireNonNull(currentUserResolver);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.companyReadService = Objects.requireNonNull(companyReadService);
        this.companyUpdateService = Objects.requireNonNull(companyUpdateService);
    }

    @Override
    public CompanyResponse getCompany() {
        return companyReadService.getCompany();
    }

    @Override
    public CompanyResponse updateCompany(UpdateCompanyRequest request) {
        return companyUpdateService.updateCompany(request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentResponse> getDepartments() {
        CurrentUser actor = require(DEPARTMENT_READ);
        return jdbc.query("""
                        SELECT id, ikal_company_id, legal_entity_id, brand_id, name_en, name_ar, status
                        FROM departments
                        WHERE ikal_company_id = ? AND deleted_at IS NULL
                        ORDER BY name_en, id
                        """, (rs, row) -> new DepartmentResponse(
                        rs.getObject("id", UUID.class),
                        rs.getObject("ikal_company_id", UUID.class),
                        rs.getObject("legal_entity_id", UUID.class),
                        rs.getObject("brand_id", UUID.class),
                        rs.getString("name_en"), rs.getString("name_ar"), rs.getString("status")),
                actor.ikalCompanyId());
    }

    @Override
    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(DEPARTMENT_MANAGE);
        if (!actor.ikalCompanyId().equals(request.ikalCompanyId())
                || request.brandId() == null
                || !hierarchyBelongsToCompany(request.legalEntityId(), request.brandId(), actor.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("department");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("""
                        INSERT INTO departments
                            (id, ikal_company_id, legal_entity_id, brand_id, name_en, name_ar, status,
                             created_by, updated_by)
                        VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', ?, ?)
                        """, id, actor.ikalCompanyId(), request.legalEntityId(), request.brandId(),
                requiredText(request.nameEn(), "nameEn"), requiredText(request.nameAr(), "nameAr"),
                actor.userId(), actor.userId());
        return department(id, actor.ikalCompanyId());
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(UUID departmentId, UpdateDepartmentRequest request) {
        Objects.requireNonNull(departmentId, "departmentId is required");
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(DEPARTMENT_MANAGE);
        int changed = jdbc.update("""
                        UPDATE departments
                        SET name_en = ?, name_ar = ?, status = COALESCE(NULLIF(btrim(?), ''), status),
                            updated_at = now(), updated_by = ?, version = version + 1
                        WHERE id = ? AND ikal_company_id = ? AND deleted_at IS NULL
                        """, requiredText(request.nameEn(), "nameEn"), requiredText(request.nameAr(), "nameAr"),
                request.status(), actor.userId(), departmentId, actor.ikalCompanyId());
        if (changed != 1) throw NotFoundOrAccessDeniedException.forResource("department");
        return department(departmentId, actor.ikalCompanyId());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CostCenterResponse> getCostCenters() {
        CurrentUser actor = require(COST_CENTER_READ);
        return jdbc.query("""
                        SELECT cc.id, cc.legal_entity_id, cc.brand_id, cc.code,
                               cc.name_en, cc.name_ar, cc.status
                        FROM cost_centers cc
                        JOIN legal_entities le ON le.id = cc.legal_entity_id
                        WHERE le.ikal_company_id = ? AND cc.deleted_at IS NULL AND le.deleted_at IS NULL
                        ORDER BY cc.code, cc.id
                        """, (rs, row) -> new CostCenterResponse(
                        rs.getObject("id", UUID.class),
                        rs.getObject("legal_entity_id", UUID.class),
                        rs.getObject("brand_id", UUID.class), rs.getString("code"),
                        rs.getString("name_en"), rs.getString("name_ar"), rs.getString("status")),
                actor.ikalCompanyId());
    }

    @Override
    @Transactional
    public CostCenterResponse createCostCenter(CreateCostCenterRequest request) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(COST_CENTER_MANAGE);
        if (request.brandId() == null
                || !hierarchyBelongsToCompany(request.legalEntityId(), request.brandId(), actor.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("cost_center");
        }
        UUID id = UUID.randomUUID();
        jdbc.update("""
                        INSERT INTO cost_centers
                            (id, legal_entity_id, brand_id, code, name_en, name_ar, status,
                             created_by, updated_by)
                        VALUES (?, ?, ?, ?, ?, ?, 'ACTIVE', ?, ?)
                        """, id, request.legalEntityId(), request.brandId(), requiredText(request.code(), "code"),
                requiredText(request.nameEn(), "nameEn"), requiredText(request.nameAr(), "nameAr"),
                actor.userId(), actor.userId());
        return costCenter(id, actor.ikalCompanyId());
    }

    @Override
    @Transactional
    public CostCenterResponse updateCostCenter(UUID costCenterId, UpdateCostCenterRequest request) {
        Objects.requireNonNull(costCenterId, "costCenterId is required");
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = require(COST_CENTER_MANAGE);
        int changed = jdbc.update("""
                        UPDATE cost_centers cc
                        SET name_en = ?, name_ar = ?, status = COALESCE(NULLIF(btrim(?), ''), cc.status),
                            updated_at = now(), updated_by = ?, version = cc.version + 1
                        FROM legal_entities le
                        WHERE cc.id = ? AND le.id = cc.legal_entity_id AND le.ikal_company_id = ?
                          AND cc.deleted_at IS NULL AND le.deleted_at IS NULL
                        """, requiredText(request.nameEn(), "nameEn"), requiredText(request.nameAr(), "nameAr"),
                request.status(), actor.userId(), costCenterId, actor.ikalCompanyId());
        if (changed != 1) throw NotFoundOrAccessDeniedException.forResource("cost_center");
        return costCenter(costCenterId, actor.ikalCompanyId());
    }

    private CurrentUser require(String permission) {
        CurrentUser actor = currentUserResolver.currentUser();
        permissionService.require(actor, permission, RequiredScope.ikalCompany(actor.ikalCompanyId()));
        return actor;
    }

    private boolean hierarchyBelongsToCompany(UUID legalEntityId, UUID brandId, UUID companyId) {
        Long count = jdbc.queryForObject("""
                        SELECT count(*) FROM legal_entities le
                        JOIN brands b ON b.id = ?
                        WHERE le.id = ? AND le.ikal_company_id = ? AND b.ikal_company_id = ?
                          AND (b.legal_entity_id IS NULL OR b.legal_entity_id = le.id)
                          AND le.deleted_at IS NULL AND b.deleted_at IS NULL
                        """, Long.class, brandId, legalEntityId, companyId, companyId);
        return count != null && count == 1L;
    }

    private DepartmentResponse department(UUID id, UUID companyId) {
        List<DepartmentResponse> rows = jdbc.query("""
                        SELECT id, ikal_company_id, legal_entity_id, brand_id, name_en, name_ar, status
                        FROM departments WHERE id = ? AND ikal_company_id = ? AND deleted_at IS NULL
                        """, (rs, row) -> new DepartmentResponse(
                        rs.getObject("id", UUID.class), rs.getObject("ikal_company_id", UUID.class),
                        rs.getObject("legal_entity_id", UUID.class), rs.getObject("brand_id", UUID.class),
                        rs.getString("name_en"), rs.getString("name_ar"), rs.getString("status")), id, companyId);
        if (rows.size() != 1) throw NotFoundOrAccessDeniedException.forResource("department");
        return rows.getFirst();
    }

    private CostCenterResponse costCenter(UUID id, UUID companyId) {
        List<CostCenterResponse> rows = jdbc.query("""
                        SELECT cc.id, cc.legal_entity_id, cc.brand_id, cc.code,
                               cc.name_en, cc.name_ar, cc.status
                        FROM cost_centers cc JOIN legal_entities le ON le.id = cc.legal_entity_id
                        WHERE cc.id = ? AND le.ikal_company_id = ?
                          AND cc.deleted_at IS NULL AND le.deleted_at IS NULL
                        """, (rs, row) -> new CostCenterResponse(
                        rs.getObject("id", UUID.class), rs.getObject("legal_entity_id", UUID.class),
                        rs.getObject("brand_id", UUID.class), rs.getString("code"),
                        rs.getString("name_en"), rs.getString("name_ar"), rs.getString("status")), id, companyId);
        if (rows.size() != 1) throw NotFoundOrAccessDeniedException.forResource("cost_center");
        return rows.getFirst();
    }

    private static String requiredText(String value, String field) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(field + " is required");
        return value.trim();
    }
}
