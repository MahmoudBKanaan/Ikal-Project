-- Company tenancy remains mandatory on app_users, but it no longer implies an
-- IKAL_COMPANY authorization grant. Capture the legacy impact, reconcile valid
-- managers, then leave only explicit, policy-compatible assignments active.

INSERT INTO access_scopes (
    id, ikal_company_id, scope_type, scope_id, name_en, name_ar,
    created_at, updated_at, version)
SELECT md5('explicit-company-scope-' || company.id::text)::uuid,
       company.id, 'IKAL_COMPANY', company.id,
       company.name_en || ' — company-wide access',
       COALESCE(company.name_ar, company.name_en) || ' — وصول على مستوى الشركة',
       now(), now(), 0
FROM ikal_companies company
WHERE company.deleted_at IS NULL
ON CONFLICT (ikal_company_id, scope_type, scope_id) DO UPDATE SET
    deleted_at = NULL,
    deleted_by = NULL,
    updated_at = now();

-- Shadow snapshot: these users would have been denied by strict explicit-company
-- enforcement before reconciliation. This append-only evidence precedes mutation.
INSERT INTO audit_events (
    id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
    details_json, created_at)
SELECT uuid_generate_v4(), app_user.ikal_company_id, NULL,
       'security.company_scope.shadow_would_deny', 'APP_USER', app_user.id,
       jsonb_build_object(
           'tenantId', app_user.ikal_company_id,
           'userType', app_user.user_type,
           'accessBasis', 'LEGACY_TENANCY_WITHOUT_EXPLICIT_COMPANY_SCOPE'),
       now()
FROM app_users app_user
WHERE app_user.deleted_at IS NULL
  AND app_user.status = 'ACTIVE'
  AND EXISTS (
      SELECT 1
      FROM user_roles assignment
      JOIN roles role ON role.id = assignment.role_id
      JOIN role_permissions role_permission ON role_permission.role_id = role.id
      JOIN permissions permission ON permission.id = role_permission.permission_id
      WHERE assignment.user_id = app_user.id
        AND assignment.deleted_at IS NULL
        AND role.deleted_at IS NULL
        AND role_permission.deleted_at IS NULL
        AND permission.deleted_at IS NULL
        AND permission.code NOT IN ('employee.self.read', 'employee.self.manage'))
  AND NOT EXISTS (
      SELECT 1
      FROM user_access_scopes assignment
      JOIN access_scopes scope ON scope.id = assignment.access_scope_id
      WHERE assignment.user_id = app_user.id
        AND assignment.deleted_at IS NULL
        AND scope.deleted_at IS NULL
        AND scope.scope_type = 'IKAL_COMPANY'
        AND scope.scope_id = app_user.ikal_company_id);

-- Approved internal managers receive the explicit grant before strict application
-- enforcement is enabled. Account tenancy itself is never used as the grant.
WITH granted AS (
    INSERT INTO user_access_scopes (
        id, user_id, access_scope_id, created_at, updated_at, version)
    SELECT md5('explicit-company-assignment-' || app_user.id::text)::uuid,
           app_user.id, scope.id, now(), now(), 0
    FROM app_users app_user
    JOIN access_scopes scope
      ON scope.ikal_company_id = app_user.ikal_company_id
     AND scope.scope_type = 'IKAL_COMPANY'
     AND scope.scope_id = app_user.ikal_company_id
     AND scope.deleted_at IS NULL
    WHERE app_user.deleted_at IS NULL
      AND app_user.status = 'ACTIVE'
      AND app_user.user_type = 'INTERNAL'
      AND EXISTS (
          SELECT 1
          FROM user_roles assignment
          JOIN roles role ON role.id = assignment.role_id
          WHERE assignment.user_id = app_user.id
            AND assignment.deleted_at IS NULL
            AND role.deleted_at IS NULL
            AND role.status = 'ACTIVE'
            AND lower(role.code) IN (
                'ceo', 'system.admin', 'system_admin', 'dev_super_admin', 'dev.full.access',
                'operations_manager', 'finance_manager', 'hr_manager', 'marketing_manager',
                'content_manager', 'customer_service_manager'))
    ON CONFLICT (user_id, access_scope_id) DO UPDATE SET
        deleted_at = NULL,
        deleted_by = NULL,
        updated_at = now()
    RETURNING user_id, access_scope_id
)
INSERT INTO audit_events (
    id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
    details_json, created_at)
SELECT uuid_generate_v4(), app_user.ikal_company_id, NULL,
       'security.company_scope.backfilled', 'ACCESS_SCOPE', granted.access_scope_id,
       jsonb_build_object('userId', granted.user_id, 'reason', 'APPROVED_INTERNAL_MANAGEMENT_ROLE'),
       now()
FROM granted
JOIN app_users app_user ON app_user.id = granted.user_id;

-- Remove inappropriate legacy company-wide grants while preserving the assignment
-- row and recording every correction in the append-only audit log.
WITH removed AS (
    UPDATE user_access_scopes assignment
    SET deleted_at = now(),
        deleted_by = assignment.user_id,
        updated_at = now(),
        updated_by = assignment.user_id,
        version = assignment.version + 1
    FROM access_scopes scope, app_users app_user
    WHERE assignment.access_scope_id = scope.id
      AND assignment.user_id = app_user.id
      AND assignment.deleted_at IS NULL
      AND scope.deleted_at IS NULL
      AND scope.scope_type = 'IKAL_COMPANY'
      AND (
          app_user.user_type <> 'INTERNAL'
          OR NOT EXISTS (
              SELECT 1
              FROM user_roles role_assignment
              JOIN roles role ON role.id = role_assignment.role_id
              WHERE role_assignment.user_id = app_user.id
                AND role_assignment.deleted_at IS NULL
                AND role.deleted_at IS NULL
                AND role.status = 'ACTIVE'
                AND lower(role.code) IN (
                    'ceo', 'system.admin', 'system_admin', 'dev_super_admin', 'dev.full.access',
                    'operations_manager', 'finance_manager', 'hr_manager', 'marketing_manager',
                    'content_manager', 'customer_service_manager')))
    RETURNING assignment.user_id, assignment.access_scope_id
)
INSERT INTO audit_events (
    id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
    details_json, created_at)
SELECT uuid_generate_v4(), app_user.ikal_company_id, NULL,
       'security.company_scope.removed_incompatible', 'ACCESS_SCOPE', removed.access_scope_id,
       jsonb_build_object('userId', removed.user_id, 'userType', app_user.user_type),
       now()
FROM removed
JOIN app_users app_user ON app_user.id = removed.user_id;

-- Soft-remove role assignments that are incompatible with the identity category.
WITH removed AS (
    UPDATE user_roles assignment
    SET deleted_at = now(),
        deleted_by = assignment.user_id,
        updated_at = now(),
        updated_by = assignment.user_id,
        version = assignment.version + 1
    FROM roles role, app_users app_user
    WHERE assignment.role_id = role.id
      AND assignment.user_id = app_user.id
      AND assignment.deleted_at IS NULL
      AND role.deleted_at IS NULL
      AND (
          app_user.user_type IN ('CUSTOMER', 'APPLICANT')
          OR (app_user.user_type = 'EMPLOYEE'
              AND lower(role.code) NOT IN ('employee', 'delivery.courier', 'salesperson', 'cashier'))
          OR (app_user.user_type = 'INTERNAL' AND lower(role.code) = 'delivery.courier')
          OR (app_user.user_type = 'SYSTEM'
              AND lower(role.code) NOT IN (
                  'system.admin', 'system_admin', 'dev_super_admin', 'dev.full.access')))
    RETURNING assignment.user_id, assignment.role_id, role.code
)
INSERT INTO audit_events (
    id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
    details_json, created_at)
SELECT uuid_generate_v4(), app_user.ikal_company_id, NULL,
       'security.role.removed_incompatible', 'ROLE', removed.role_id,
       jsonb_build_object(
           'userId', removed.user_id,
           'userType', app_user.user_type,
           'roleCode', removed.code),
       now()
FROM removed
JOIN app_users app_user ON app_user.id = removed.user_id;

-- Reconcile other assignments which the compatibility policy can never allow:
-- delegated SELF, any management scope on public identities, broad employee legal
-- scope, and courier scopes unrelated to their brand/outlet assignments.
WITH removed AS (
    UPDATE user_access_scopes assignment
    SET deleted_at = now(),
        deleted_by = assignment.user_id,
        updated_at = now(),
        updated_by = assignment.user_id,
        version = assignment.version + 1
    FROM access_scopes scope, app_users app_user
    WHERE assignment.access_scope_id = scope.id
      AND assignment.user_id = app_user.id
      AND assignment.deleted_at IS NULL
      AND scope.deleted_at IS NULL
      AND (
          scope.scope_type = 'SELF'
          OR app_user.user_type IN ('CUSTOMER', 'APPLICANT')
          OR (app_user.user_type = 'EMPLOYEE' AND scope.scope_type = 'LEGAL_ENTITY')
          OR (
              app_user.user_type = 'EMPLOYEE'
              AND scope.scope_type NOT IN ('BRAND', 'OUTLET')
              AND EXISTS (
                  SELECT 1
                  FROM user_roles role_assignment
                  JOIN roles role ON role.id = role_assignment.role_id
                  WHERE role_assignment.user_id = app_user.id
                    AND role_assignment.deleted_at IS NULL
                    AND role.deleted_at IS NULL
                    AND role.status = 'ACTIVE'
                    AND lower(role.code) = 'delivery.courier')))
    RETURNING assignment.user_id, assignment.access_scope_id, scope.scope_type
)
INSERT INTO audit_events (
    id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
    details_json, created_at)
SELECT uuid_generate_v4(), app_user.ikal_company_id, NULL,
       'security.scope.removed_incompatible', 'ACCESS_SCOPE', removed.access_scope_id,
       jsonb_build_object(
           'userId', removed.user_id,
           'userType', app_user.user_type,
           'scopeType', removed.scope_type),
       now()
FROM removed
JOIN app_users app_user ON app_user.id = removed.user_id;
