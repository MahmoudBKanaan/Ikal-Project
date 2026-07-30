package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.support.BaseIntegrationTest;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CurrentUserResolverIT extends BaseIntegrationTest {

    private JdbcTemplate jdbcTemplate;
    private CurrentUserResolver resolver;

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
        resolver = new CurrentUserResolver(jdbcTemplate, new UserPermissionQueryService(jdbcTemplate));
    }

    @Test
    void resolvesCurrentUserFromJwtSubjectAndSecurityAssignments() {
        UUID companyId = insertCompany();
        String subject = "oidc|" + UUID.randomUUID();
        UUID userId = insertUser(companyId, subject, "ACTIVE");
        UUID roleId = insertRole(companyId);
        UUID permissionId = insertPermission("security.user.manage");
        UUID outletId = UUID.randomUUID();
        UUID accessScopeId = insertAccessScope(companyId, ScopeType.OUTLET, outletId);
        insertUserRole(userId, roleId);
        insertRolePermission(roleId, permissionId);
        insertUserAccessScope(userId, accessScopeId);

        CurrentUser currentUser = resolver.resolve(jwtAuthentication(subject));

        assertThat(currentUser.userId()).isEqualTo(userId);
        assertThat(currentUser.ikalCompanyId()).isEqualTo(companyId);
        assertThat(currentUser.subject()).isEqualTo(subject);
        assertThat(currentUser.permissions()).containsExactly("security.user.manage");
        assertThat(currentUser.scopes()).containsExactly(new ResolvedScope(ScopeType.OUTLET, outletId));
    }

    @Test
    void rejectsUnknownOrDisabledUsers() {
        UUID companyId = insertCompany();
        String disabledSubject = "oidc|" + UUID.randomUUID();
        insertUser(companyId, disabledSubject, "DISABLED");

        assertThatThrownBy(() -> resolver.resolve(jwtAuthentication("oidc|" + UUID.randomUUID())))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authenticated user is not registered or active");
        assertThatThrownBy(() -> resolver.resolve(jwtAuthentication(disabledSubject)))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authenticated user is not registered or active");
    }

    @Test
    void rejectsJwtWithoutSubject() {
        assertThatThrownBy(() -> resolver.resolve(jwtAuthentication("")))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("JWT subject is required");
    }

    private JwtAuthenticationToken jwtAuthentication(String subject) {
        Jwt jwt = Jwt.withTokenValue("token")
                .headers(headers -> headers.putAll(Map.of("alg", "none")))
                .subject(subject)
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build();
        return new JwtAuthenticationToken(jwt, java.util.List.of(new SimpleGrantedAuthority("SCOPE_test")));
    }

    private UUID insertCompany() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO ikal_companies (
                    name_en, name_ar, code, country_code, timezone, default_currency, status
                )
                VALUES ('Resolver Test Company', 'Resolver Test Company AR', ?, 'SA', 'Asia/Riyadh', 'SAR', 'ACTIVE')
                RETURNING id
                """,
                UUID.class,
                "IKAL-" + UUID.randomUUID());
    }

    private UUID insertUser(UUID companyId, String subject, String status) {
        UUID userId = jdbcTemplate.queryForObject(
                """
                INSERT INTO app_users (
                    email, display_name, user_type, status, ikal_company_id
                )
                VALUES ('resolver@example.com', 'Resolver User', 'INTERNAL', ?, ?)
                RETURNING id
                """,
                UUID.class,
                status,
                companyId);
        jdbcTemplate.update(
                """
                INSERT INTO user_identities (user_id, provider, provider_subject, verified)
                VALUES (?, 'LOCAL_PASSWORD', ?, true)
                """,
                userId,
                subject);
        return userId;
    }

    private UUID insertRole(UUID companyId) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO roles (code, name_en, status, ikal_company_id)
                VALUES (?, 'Security Manager', 'ACTIVE', ?)
                RETURNING id
                """,
                UUID.class,
                "security.manager." + UUID.randomUUID(),
                companyId);
    }

    private UUID insertPermission(String code) {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO permissions (code, domain, resource, action)
                VALUES (?, 'security', 'user', 'manage')
                ON CONFLICT (code) DO UPDATE SET code = EXCLUDED.code
                RETURNING id
                """,
                UUID.class,
                code);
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

    private void insertUserRole(UUID userId, UUID roleId) {
        jdbcTemplate.update("INSERT INTO user_roles (user_id, role_id) VALUES (?, ?)", userId, roleId);
    }

    private void insertRolePermission(UUID roleId, UUID permissionId) {
        jdbcTemplate.update("INSERT INTO role_permissions (role_id, permission_id) VALUES (?, ?)", roleId, permissionId);
    }

    private void insertUserAccessScope(UUID userId, UUID accessScopeId) {
        jdbcTemplate.update(
                "INSERT INTO user_access_scopes (user_id, access_scope_id) VALUES (?, ?)",
                userId,
                accessScopeId);
    }
}
