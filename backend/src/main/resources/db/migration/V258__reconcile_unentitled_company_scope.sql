-- Correct legacy and development-fixture over-grants. Company tenancy is an
-- organizational attribute; an active company scope is retained only for an
-- active, eligible internal account with an intentional exact assignment.

-- The six generic directory accounts were historically given CEO solely to make
-- permission/scope experiments convenient. Their labels describe narrower roles,
-- and the development seed now leaves them unassigned for an administrator to
-- configure explicitly.
WITH removed AS (
    UPDATE user_roles assignment
    SET deleted_at = now(),
        deleted_by = assignment.user_id,
        updated_at = now(),
        updated_by = assignment.user_id,
        version = assignment.version + 1
    FROM app_users app_user, roles role
    WHERE assignment.user_id = app_user.id
      AND assignment.role_id = role.id
      AND assignment.deleted_at IS NULL
      AND app_user.id IN (
          SELECT md5('dev-internal-user-' || n)::uuid
          FROM generate_series(1, 6) g(n))
      AND lower(role.code) = 'ceo'
    RETURNING assignment.user_id, assignment.role_id
)
INSERT INTO audit_events (
    id, ikal_company_id, actor_user_id, action, resource_type, resource_id,
    details_json, created_at)
SELECT uuid_generate_v4(), app_user.ikal_company_id, NULL,
       'security.role.removed_seed_overgrant', 'ROLE', removed.role_id,
       jsonb_build_object(
           'userId', removed.user_id,
           'reason', 'LEGACY_DEVELOPMENT_DIRECTORY_BLANKET_CEO_ASSIGNMENT'),
       now()
FROM removed
JOIN app_users app_user ON app_user.id = removed.user_id;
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
          app_user.status <> 'ACTIVE'
          OR app_user.user_type <> 'INTERNAL'
          OR scope.scope_id <> app_user.ikal_company_id
          OR app_user.id IN (
              SELECT md5('dev-internal-user-' || n)::uuid
              FROM generate_series(1, 6) g(n))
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
       'security.company_scope.removed_not_entitled', 'ACCESS_SCOPE', removed.access_scope_id,
       jsonb_build_object(
           'userId', removed.user_id,
           'userType', app_user.user_type,
           'userStatus', app_user.status,
           'reason', CASE
               WHEN app_user.id IN (
                   SELECT md5('dev-internal-user-' || n)::uuid
                   FROM generate_series(1, 6) g(n))
                   THEN 'LEGACY_DEVELOPMENT_DIRECTORY_BLANKET_SCOPE_ASSIGNMENT'
               WHEN app_user.status <> 'ACTIVE' THEN 'ACCOUNT_NOT_ACTIVE'
               WHEN app_user.user_type <> 'INTERNAL' THEN 'USER_TYPE_NOT_ELIGIBLE'
               ELSE 'NO_ACTIVE_COMPATIBLE_MANAGEMENT_ROLE'
           END),
       now()
FROM removed
JOIN app_users app_user ON app_user.id = removed.user_id;
