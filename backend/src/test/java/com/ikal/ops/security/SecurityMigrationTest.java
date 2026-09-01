package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.support.BaseIntegrationTest;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SecurityMigrationTest extends BaseIntegrationTest {

    @BeforeEach
    void migrateSchema() {
        Flyway flyway = Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load();
        flyway.clean();
        flyway.migrate();
    }

    @Test
    void securityMigrationsCreateKnowledgeBaseSecurityTablesAndColumns() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            assertThat(columns(statement, "app_users"))
                    .contains(
                            "id",
                            "ikal_company_id",
                            "email",
                            "phone",
                            "display_name",
                            "user_type",
                            "status",
                            "mfa_enabled",
                            "last_login_at",
                            "failed_login_attempts",
                            "login_locked_until",
                            "created_at",
                            "created_by",
                            "updated_at",
                            "updated_by",
                            "deleted_at",
                            "deleted_by",
                            "version")
                    .doesNotContain("external_subject", "identity_provider_subject", "full_name_en", "full_name_ar");
            assertThat(columns(statement, "user_identities"))
                    .contains(
                            "id",
                            "user_id",
                            "provider",
                            "provider_subject",
                            "email",
                            "phone",
                            "verified",
                            "linked_at");
            assertThat(columns(statement, "password_credentials"))
                    .containsExactlyInAnyOrder("user_id", "password_hash", "changed_at", "force_reset");
            assertThat(columns(statement, "otp_verifications"))
                    .containsExactlyInAnyOrder(
                            "id", "phone", "purpose", "otp_hash", "expires_at", "attempts", "max_attempts", "status", "ip_address");
            assertThat(columns(statement, "refresh_tokens"))
                    .containsExactlyInAnyOrder(
                            "id",
                            "user_id",
                            "token_hash",
                            "token_family_id",
                            "issued_at",
                            "expires_at",
                            "last_used_at",
                            "revoked_at",
                            "replaced_by_token_id",
                            "revocation_reason");
            assertThat(columns(statement, "password_reset_tokens"))
                    .containsExactlyInAnyOrder(
                            "id",
                            "user_id",
                            "token_hash",
                            "issued_at",
                            "expires_at",
                            "used_at",
                            "revoked_at",
                            "status",
                            "request_ip_address");
            assertThat(columns(statement, "customers"))
                    .containsExactlyInAnyOrder(
                            "id", "ikal_company_id", "app_user_id", "full_name", "phone", "email",
                            "status", "created_at", "created_by", "updated_at", "updated_by",
                            "deleted_at", "deleted_by", "version", "normalized_phone_search_text",
                            "normalized_search_text", "profile_image_file_id");
            assertThat(columns(statement, "mfa_enrollments"))
                    .containsExactlyInAnyOrder(
                            "id", "user_id", "method", "credential_secret_ref", "status",
                            "enrolled_at", "verified_at", "revoked_at");
            assertThat(columns(statement, "roles"))
                    .contains("id", "ikal_company_id", "code", "name_en", "name_ar", "status", "version");
            assertThat(columns(statement, "permissions"))
                    .contains("id", "code", "domain", "resource", "action", "description_en", "description_ar");
            assertThat(columns(statement, "role_permissions"))
                    .contains("id", "role_id", "permission_id", "created_at", "deleted_at", "version");
            assertThat(columns(statement, "user_roles"))
                    .contains("id", "user_id", "role_id", "created_at", "deleted_at", "version");
            assertThat(columns(statement, "access_scopes"))
                    .contains("id", "ikal_company_id", "scope_type", "scope_id", "name_en", "name_ar", "version");
            assertThat(columns(statement, "user_access_scopes"))
                    .contains("id", "user_id", "access_scope_id", "created_at", "deleted_at", "version");
            assertThat(columns(statement, "security_events"))
                    .contains(
                            "id",
                            "ikal_company_id",
                            "actor_user_id",
                            "event_type",
                            "risk_level",
                            "ip_address",
                            "user_agent",
                            "request_id",
                            "details_json",
                            "created_at",
                            "resolved_at",
                            "resolved_by");
        }
    }

    @Test
    void securityMigrationsCreateScopeAndAssignmentConstraintsAndIndexes() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            assertThat(constraints(statement))
                    .contains(
                            "uq_roles_company_code",
                            "uq_role_permissions_role_permission",
                            "uq_user_roles_user_role",
                            "uq_access_scopes_company_type_scope",
                            "uq_user_access_scopes_user_scope",
                            "uq_user_identities_provider_subject",
                            "ck_user_identities_provider_valid",
                            "ck_user_identities_provider_subject_not_blank",
                            "ck_password_credentials_password_hash_not_blank",
                            "ck_password_credentials_password_hash_encoded",
                            "ck_otp_verifications_purpose_valid",
                            "ck_otp_verifications_otp_hash_not_blank",
                            "ck_otp_verifications_otp_hash_encoded",
                            "ck_otp_verifications_attempts_non_negative",
                            "ck_otp_verifications_max_attempts_positive",
                            "ck_otp_verifications_attempts_within_maximum",
                            "ck_otp_verifications_status_attempts_consistent",
                            "ck_otp_verifications_status_valid",
                            "uq_refresh_tokens_token_hash",
                            "ck_refresh_tokens_token_hash_sha256",
                            "ck_refresh_tokens_expiry_after_issue",
                            "ck_refresh_tokens_revocation_reason_pair",
                            "uq_password_reset_tokens_token_hash",
                            "ck_password_reset_tokens_hash_sha256",
                            "ck_password_reset_tokens_expiry_after_issue",
                            "ck_password_reset_tokens_status_valid",
                            "ck_password_reset_tokens_lifecycle_consistent",
                            "uq_customers_app_user_id",
                            "ck_customers_full_name_not_blank",
                            "ck_customers_phone_not_blank",
                            "ck_customers_status_valid",
                            "ck_mfa_enrollments_method_valid",
                            "ck_mfa_enrollments_secret_ref",
                            "ck_mfa_enrollments_status_valid",
                            "ck_mfa_enrollments_lifecycle",
                            "ck_app_users_display_name_not_blank",
                            "ck_app_users_failed_login_attempts_non_negative",
                            "ck_permissions_domain_not_blank",
                            "ck_permissions_resource_not_blank",
                            "ck_permissions_action_not_blank",
                            "ck_access_scopes_scope_type_not_blank",
                            "ck_access_scopes_name_en_not_blank",
                            "ck_security_events_event_type_not_blank",
                            "ck_security_events_risk_level_not_blank",
                            "ck_security_events_resolved_by_requires_resolved_at",
                            "ck_security_events_resolution_fields_together",
                            "ck_security_events_details_json_object");

            assertThat(indexes(statement))
                    .contains(
                            "ix_app_users_ikal_company_id",
                            "ix_app_users_login_locked_until",
                            "ix_user_identities_user_id",
                            "ix_user_identities_provider_subject",
                            "ix_otp_verifications_phone_purpose_status",
                            "ix_otp_verifications_expires_at",
                            "ix_refresh_tokens_user_active",
                            "ix_refresh_tokens_family_id",
                            "ix_refresh_tokens_expires_at",
                            "ix_password_reset_tokens_user_status",
                            "ix_password_reset_tokens_expires_at",
                            "uq_app_users_active_email_ci",
                            "ix_customers_ikal_company_id",
                            "ix_customers_phone",
                            "ix_customers_email_ci",
                            "ix_mfa_enrollments_user_status",
                            "uq_mfa_enrollments_active_user_method",
                            "ix_roles_ikal_company_id",
                            "ix_permissions_domain_resource_action",
                            "ix_role_permissions_role_id",
                            "ix_role_permissions_permission_id",
                            "ix_user_roles_user_id",
                            "ix_user_roles_role_id",
                            "ix_access_scopes_ikal_company_id",
                            "ix_access_scopes_scope_lookup",
                            "ix_user_access_scopes_user_id",
                            "ix_user_access_scopes_access_scope_id",
                            "ix_security_events_ikal_company_id_created_at",
                            "ix_security_events_actor_user_id_created_at",
                            "ix_security_events_request_id",
                            "ix_security_events_unresolved");
        }
    }

    @Test
    void postgresEnforcesSecurityMigrationConstraints() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            UUID companyId = insertCompany(statement);

            assertThatThrownBy(() -> statement.execute(
                            """
                            WITH new_user AS (
                                INSERT INTO app_users (
                                    ikal_company_id, email, display_name, user_type, status
                                ) VALUES (
                                    '%s', 'invalid-user@example.com', 'Invalid User', 'INTERNAL', 'ACTIVE'
                                )
                                RETURNING id
                            )
                            INSERT INTO user_identities (
                                user_id, provider, provider_subject, verified
                            )
                            SELECT id, 'LOCAL_PASSWORD', '   ', true FROM new_user
                            """.formatted(companyId)))
                    .hasMessageContaining("ck_user_identities_provider_subject_not_blank");

            statement.execute(
                    """
                    INSERT INTO roles (ikal_company_id, code, name_en, status)
                    VALUES ('%s', 'security.manager', 'Security Manager', 'ACTIVE')
                    """.formatted(companyId));

            assertThatThrownBy(() -> statement.execute(
                            """
                            INSERT INTO roles (ikal_company_id, code, name_en, status)
                            VALUES ('%s', 'security.manager', 'Duplicate Security Manager', 'ACTIVE')
                            """.formatted(companyId)))
                    .hasMessageContaining("uq_roles_company_code");
        }
    }

    @Test
    void securitySeedMigrationInsertsDefaultPermissionsFromKnowledgeBase() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet count = statement.executeQuery("SELECT count(*) FROM permissions")) {
                assertThat(count.next()).isTrue();
                assertThat(count.getInt(1)).isGreaterThanOrEqualTo(208);
            }

            try (ResultSet permissions = statement.executeQuery(
                    """
                    SELECT code, domain, resource, action
                    FROM permissions
                    WHERE code IN (
                        'accounting.cost_center.manage',
                        'accounting.cost_center.read',
                        'ikal.ceo',
                        'organization.company.manage',
                        'organization.company.read',
                        'organization.department.manage',
                        'organization.department.read',
                        'security.user.manage',
                        'security.role.manage',
                        'security.scope.manage',
                        'security.permission.manage',
                        'system.admin',
                        'orders.order.read',
                        'payroll.run.approve'
                    )
                    ORDER BY code
                    """)) {
                assertThat(readPermissionRows(permissions))
                        .containsExactly(
                                "accounting.cost_center.manage|accounting|cost_center|manage",
                                "accounting.cost_center.read|accounting|cost_center|read",
                                "ikal.ceo|ikal|ceo|access",
                                "orders.order.read|orders|order|read",
                                "organization.company.manage|organization|company|manage",
                                "organization.company.read|organization|company|read",
                                "organization.department.manage|organization|department|manage",
                                "organization.department.read|organization|department|read",
                                "payroll.run.approve|payroll|run|approve",
                                "security.permission.manage|security|permission|manage",
                                "security.role.manage|security|role|manage",
                                "security.scope.manage|security|scope|manage",
                                "security.user.manage|security|user|manage",
                                "system.admin|system|admin|access");
            }
        }
    }

    @Test
    void securitySeedMigrationInsertsDefaultRolesWithoutUserAssignments() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet roles = statement.executeQuery(
                    """
                    SELECT role.code, role.name_en, role.status, company.code AS company_code
                    FROM roles role
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code IN ('ceo', 'system.admin')
                    ORDER BY role.code
                    """)) {
                assertThat(readRoleRows(roles))
                        .containsExactly(
                                "ceo|CEO|ACTIVE|IKAL",
                                "system.admin|System Admin|ACTIVE|IKAL");
            }

            try (ResultSet rolePermissions = statement.executeQuery(
                    """
                    SELECT role.code AS role_code, permission.code AS permission_code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'system.admin'
                    ORDER BY role.code, permission.code
                    """)) {
                assertThat(readRolePermissionRows(rolePermissions))
                        .containsExactly(
                                "system.admin|analytics.metric_definition.manage",
                                "system.admin|analytics.metric_definition.read",
                                "system.admin|attendance.device.manage",
                                "system.admin|attendance.device.read",
                                "system.admin|attendance.raw_event.read",
                                "system.admin|audit.event.read",
                                "system.admin|audit.export",
                                "system.admin|audit.read",
                                "system.admin|audit.security.read",
                                "system.admin|audit.security_event.read",
                                "system.admin|audit.security_event.resolve",
                                "system.admin|config.manage",
                                "system.admin|config.read",
                                "system.admin|integration.provider.manage",
                                "system.admin|integration.provider.read",
                                "system.admin|integration.read",
                                "system.admin|integration.webhook.read",
                                "system.admin|organization.company.manage",
                                "system.admin|organization.company.read",
                                "system.admin|platform.sales_channel.manage",
                                "system.admin|platform.sales_channel.read",
                                "system.admin|security.permission.manage",
                                "system.admin|security.permission.read",
                                "system.admin|security.role.manage",
                                "system.admin|security.role.read",
                                "system.admin|security.scope.manage",
                                "system.admin|security.scope.read",
                                "system.admin|security.session.revoke",
                                "system.admin|security.user.manage",
                                "system.admin|security.user.read",
                                "system.admin|social.account.connect",
                                "system.admin|social.account.read",
                                "system.admin|system.admin",
                                "system.admin|zatca.profile.manage",
                                "system.admin|zatca.profile.read",
                                "system.admin|zatca.submission.read",
                                "system.admin|zatca.submission.retry");
            }

            try (ResultSet userRoles = statement.executeQuery("SELECT count(*) FROM user_roles")) {
                assertThat(userRoles.next()).isTrue();
                assertThat(userRoles.getInt(1)).isZero();
            }
        }
    }

    @Test
    void systemAdminRoleSeedReceivesTechnicalConfigurationPermissionsWithoutFinancialApprovals() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet representativePermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'system.admin'
                      AND permission.code IN (
                          'system.admin',
                          'security.permission.manage',
                          'platform.sales_channel.manage',
                          'integration.provider.manage',
                          'integration.webhook.read',
                          'attendance.device.manage',
                          'social.account.connect',
                          'analytics.metric_definition.manage',
                          'zatca.profile.manage',
                          'zatca.submission.retry'
                      )
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(representativePermissions, "code"))
                        .containsExactly(
                                "analytics.metric_definition.manage",
                                "attendance.device.manage",
                                "integration.provider.manage",
                                "integration.webhook.read",
                                "platform.sales_channel.manage",
                                "security.permission.manage",
                                "social.account.connect",
                                "system.admin",
                                "zatca.profile.manage",
                                "zatca.submission.retry");
            }

            try (ResultSet approvalPermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'system.admin'
                      AND permission.action IN ('approve', 'approve_difference', 'pay', 'post', 'reverse')
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(approvalPermissions, "code")).isEmpty();
            }
        }
    }

    @Test
    void systemAdminSeedExcludesHrSensitiveLegalFinancialRefundAndPayrollPermissions() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement();
                ResultSet restrictedPermissions = statement.executeQuery(
                        """
                        SELECT permission.code
                        FROM roles role
                        JOIN role_permissions role_permission ON role_permission.role_id = role.id
                        JOIN permissions permission ON permission.id = role_permission.permission_id
                        JOIN ikal_companies company ON company.id = role.ikal_company_id
                        WHERE company.code = 'IKAL'
                          AND role.code = 'system.admin'
                          AND role.deleted_at IS NULL
                          AND role_permission.deleted_at IS NULL
                          AND permission.deleted_at IS NULL
                          AND (
                              permission.domain IN (
                                  'accounting', 'finance', 'financial', 'legal', 'legal_entity',
                                  'payment', 'payments', 'payroll', 'vat'
                              )
                              OR (
                                  permission.domain = 'hr'
                                  AND (
                                      permission.code LIKE '%.sensitive%'
                                      OR permission.resource IN ('salary', 'salary_profile', 'employee_sensitive')
                                      OR permission.action IN ('sensitive', 'pay', 'approve')
                                  )
                              )
                              OR permission.code LIKE '%refund%'
                              OR permission.resource = 'refund'
                              OR permission.action = 'refund'
                          )
                        ORDER BY permission.code
                        """)) {
            assertThat(readStringColumn(restrictedPermissions, "code")).isEmpty();
        }
    }

    @Test
    void ceoRoleSeedReceivesAllBusinessPermissionsWithoutTechnicalAdministration() throws Exception {
        try (Connection connection = openConnection();
                Statement statement = connection.createStatement()) {
            try (ResultSet missingBusinessPermissions = statement.executeQuery(
                    """
                    SELECT count(*)
                    FROM permissions permission
                    WHERE permission.domain NOT IN ('audit', 'security', 'system')
                      AND permission.code <> 'system.admin'
                      AND permission.code <> 'integration.payload.raw.read'
                      AND NOT EXISTS (
                          SELECT 1
                          FROM role_permissions role_permission
                          JOIN roles role ON role.id = role_permission.role_id
                          JOIN ikal_companies company ON company.id = role.ikal_company_id
                          WHERE company.code = 'IKAL'
                            AND role.code = 'ceo'
                            AND role_permission.permission_id = permission.id
                      )
                    """)) {
                assertThat(missingBusinessPermissions.next()).isTrue();
                assertThat(missingBusinessPermissions.getInt(1)).isZero();
            }

            try (ResultSet technicalPermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'ceo'
                      AND (
                          permission.domain IN ('audit', 'security', 'system')
                          OR permission.code = 'system.admin'
                      )
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(technicalPermissions, "code")).isEmpty();
            }

            try (ResultSet representativeBusinessPermissions = statement.executeQuery(
                    """
                    SELECT permission.code
                    FROM roles role
                    JOIN role_permissions role_permission ON role_permission.role_id = role.id
                    JOIN permissions permission ON permission.id = role_permission.permission_id
                    JOIN ikal_companies company ON company.id = role.ikal_company_id
                    WHERE company.code = 'IKAL'
                      AND role.code = 'ceo'
                      AND permission.code IN (
                          'ikal.ceo',
                          'analytics.executive.read',
                          'orders.order.read',
                          'payroll.run.approve',
                          'vat.report.approve',
                          'zatca.submission.retry'
                      )
                    ORDER BY permission.code
                    """)) {
                assertThat(readStringColumn(representativeBusinessPermissions, "code"))
                        .containsExactly(
                                "analytics.executive.read",
                                "ikal.ceo",
                                "orders.order.read",
                                "payroll.run.approve",
                                "vat.report.approve",
                                "zatca.submission.retry");
            }
        }
    }

    private Connection openConnection() throws Exception {
        return DriverManager.getConnection(postgresJdbcUrl(), postgresUsername(), postgresPassword());
    }

    private static UUID insertCompany(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                INSERT INTO ikal_companies (
                    name_en,
                    name_ar,
                    code,
                    country_code,
                    timezone,
                    default_currency,
                    status
                )
                VALUES (
                    'Security Migration Company',
                    'Security Migration Company AR',
                    'SEC-MIG-%s',
                    'SA',
                    'Asia/Riyadh',
                    'SAR',
                    'ACTIVE'
                )
                RETURNING id
                """.formatted(UUID.randomUUID()))) {
            assertThat(resultSet.next()).isTrue();
            return resultSet.getObject("id", UUID.class);
        }
    }

    private static List<String> columns(Statement statement, String tableName) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT column_name
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = '%s'
                """.formatted(tableName))) {
            return readStringColumn(resultSet, "column_name");
        }
    }

    private static List<String> constraints(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT conname
                FROM pg_constraint
                WHERE connamespace = 'public'::regnamespace
                """)) {
            return readStringColumn(resultSet, "conname");
        }
    }

    private static List<String> indexes(Statement statement) throws Exception {
        try (ResultSet resultSet = statement.executeQuery(
                """
                SELECT indexname
                FROM pg_indexes
                WHERE schemaname = 'public'
                """)) {
            return readStringColumn(resultSet, "indexname");
        }
    }

    private static List<String> readStringColumn(ResultSet resultSet, String columnName) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString(columnName));
        }
        return values;
    }

    private static List<String> readPermissionRows(ResultSet resultSet) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString("code")
                    + "|" + resultSet.getString("domain")
                    + "|" + resultSet.getString("resource")
                    + "|" + resultSet.getString("action"));
        }
        return values;
    }

    private static List<String> readRoleRows(ResultSet resultSet) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString("code")
                    + "|" + resultSet.getString("name_en")
                    + "|" + resultSet.getString("status")
                    + "|" + resultSet.getString("company_code"));
        }
        return values;
    }

    private static List<String> readRolePermissionRows(ResultSet resultSet) throws Exception {
        List<String> values = new ArrayList<>();
        while (resultSet.next()) {
            values.add(resultSet.getString("role_code") + "|" + resultSet.getString("permission_code"));
        }
        return values;
    }
}
