package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.support.BaseIntegrationTest;
import java.util.Set;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

class UserPermissionQueryServiceIT extends BaseIntegrationTest {

    private JdbcTemplate jdbcTemplate;
    private UserPermissionQueryService queryService;

    @BeforeEach
    void setUp() {
        Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .cleanDisabled(false)
                .load()
                .clean();
        Flyway.configure()
                .dataSource(postgresJdbcUrl(), postgresUsername(), postgresPassword())
                .locations("classpath:db/migration")
                .load()
                .migrate();

        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl(postgresJdbcUrl());
        dataSource.setUsername(postgresUsername());
        dataSource.setPassword(postgresPassword());
        jdbcTemplate = new JdbcTemplate(dataSource);
        queryService = new UserPermissionQueryService(jdbcTemplate);
    }

    @Test
    void resolvesEffectivePermissionsThroughActiveUserRoles() {
        SecurityFixture fixture = seedSecurityFixture();
        UUID ignoredPermissionId = insertPermission("orders.order.delete");
        insertRolePermission(fixture.roleId(), ignoredPermissionId, true);

        Set<String> permissions = queryService.getEffectivePermissions(fixture.userId());

        assertThat(permissions).containsExactly("orders.order.read");
    }

    @Test
    void resolvesUserAccessScopesThroughActiveAssignments() {
        SecurityFixture fixture = seedSecurityFixture();
        UUID deletedScopeId = insertAccessScope(fixture.companyId(), ScopeType.KITCHEN, UUID.randomUUID());
        insertUserAccessScope(fixture.userId(), deletedScopeId, true);

        Set<ResolvedScope> scopes = queryService.getResolvedScopes(fixture.userId());

        assertThat(scopes).containsExactly(new ResolvedScope(ScopeType.OUTLET, fixture.outletId()));
    }

    @Test
    void requiresUserId() {
        assertThatThrownBy(() -> queryService.getEffectivePermissions(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
        assertThatThrownBy(() -> queryService.getResolvedScopes(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("userId is required");
    }

    private SecurityFixture seedSecurityFixture() {
        UUID companyId = insertCompany();
        UUID userId = insertUser(companyId);
        UUID roleId = insertRole(companyId);
        UUID permissionId = insertPermission("orders.order.read");
        UUID outletId = UUID.randomUUID();
        UUID accessScopeId = insertAccessScope(companyId, ScopeType.OUTLET, outletId);

        insertUserRole(userId, roleId, false);
        insertRolePermission(roleId, permissionId, false);
        insertUserAccessScope(userId, accessScopeId, false);

        return new SecurityFixture(companyId, userId, roleId, outletId);
    }

    private UUID insertCompany() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO ikal_companies (
                    name_en, name_ar, code, country_code, timezone, default_currency, status
                )
                VALUES ('Ikal Test Company', 'Ikal Test Company AR', ?, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                "IKAL-" + UUID.randomUUID());
    }

    private UUID insertUser(UUID companyId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO app_users (
                    email, display_name, user_type, status, ikal_company_id
                )
                VALUES ('user@example.com', 'Test User', 'INTERNAL', 'ACTIVE', ?)
                RETURNING id
                """,
                UUID.class,
                companyId);
    }

    private UUID insertRole(UUID companyId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO roles (code, name_en, status, ikal_company_id)
                VALUES (?, 'Operations Manager', 'ACTIVE', ?)
                RETURNING id
                """,
                UUID.class,
                "ops.manager." + UUID.randomUUID(),
                companyId);
    }

    private UUID insertPermission(String code) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO permissions (code, domain, resource, action)
                VALUES (?, 'orders', 'order', ?)
                ON CONFLICT (code) DO UPDATE SET code = EXCLUDED.code
                RETURNING id
                """,
                UUID.class,
                code,
                code.substring(code.lastIndexOf('.') + 1));
    }

    private UUID insertAccessScope(UUID companyId, ScopeType scopeType, UUID scopeId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO access_scopes (ikal_company_id, scope_type, scope_id, name_en)
                VALUES (?, ?, ?, 'Outlet Scope')
                RETURNING id
                """,
                UUID.class,
                companyId,
                scopeType.name(),
                scopeId);
    }

    private void insertUserRole(UUID userId, UUID roleId, boolean deleted) {
        jdbcTemplate.update(
                """
                INSERT INTO user_roles (user_id, role_id, deleted_at, deleted_by)
                VALUES (?, ?, CASE WHEN ? THEN now() ELSE NULL END, CASE WHEN ? THEN uuid_generate_v4() ELSE NULL END)
                """,
                userId,
                roleId,
                deleted,
                deleted);
    }

    private void insertRolePermission(UUID roleId, UUID permissionId, boolean deleted) {
        jdbcTemplate.update(
                """
                INSERT INTO role_permissions (role_id, permission_id, deleted_at, deleted_by)
                VALUES (?, ?, CASE WHEN ? THEN now() ELSE NULL END, CASE WHEN ? THEN uuid_generate_v4() ELSE NULL END)
                """,
                roleId,
                permissionId,
                deleted,
                deleted);
    }

    private void insertUserAccessScope(UUID userId, UUID accessScopeId, boolean deleted) {
        jdbcTemplate.update(
                """
                INSERT INTO user_access_scopes (user_id, access_scope_id, deleted_at, deleted_by)
                VALUES (?, ?, CASE WHEN ? THEN now() ELSE NULL END, CASE WHEN ? THEN uuid_generate_v4() ELSE NULL END)
                """,
                userId,
                accessScopeId,
                deleted,
                deleted);
    }

    private record SecurityFixture(UUID companyId, UUID userId, UUID roleId, UUID outletId) {
    }
}
