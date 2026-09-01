package com.ikal.ops.security;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class UserPermissionQueryService {

    private static final String EFFECTIVE_PERMISSIONS_SQL = """
            SELECT DISTINCT p.code
            FROM user_roles ur
            JOIN roles r ON r.id = ur.role_id
            JOIN role_permissions rp ON rp.role_id = r.id
            JOIN permissions p ON p.id = rp.permission_id
            WHERE ur.user_id = ?
              AND ur.deleted_at IS NULL
              AND r.deleted_at IS NULL
              AND r.status = 'ACTIVE'
              AND rp.deleted_at IS NULL
              AND p.deleted_at IS NULL
            ORDER BY p.code
            """;

    private static final String RESOLVED_SCOPES_SQL = """
            SELECT DISTINCT access_scope.scope_type, access_scope.scope_id,
                            access_scope.name_en, access_scope.name_ar
            FROM user_access_scopes user_scope
            JOIN access_scopes access_scope ON access_scope.id = user_scope.access_scope_id
            WHERE user_scope.user_id = ?
              AND user_scope.deleted_at IS NULL
              AND access_scope.deleted_at IS NULL
            ORDER BY access_scope.scope_type, access_scope.scope_id
            """;

    private final JdbcTemplate jdbcTemplate;

    public UserPermissionQueryService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
    }

    public Set<String> getEffectivePermissions(UUID userId) {
        Objects.requireNonNull(userId, "userId is required");
        return new LinkedHashSet<>(jdbcTemplate.queryForList(EFFECTIVE_PERMISSIONS_SQL, String.class, userId));
    }

    public Set<ResolvedScope> getResolvedScopes(UUID userId) {
        Objects.requireNonNull(userId, "userId is required");
        return new LinkedHashSet<>(jdbcTemplate.query(RESOLVED_SCOPES_SQL, this::mapResolvedScope, userId));
    }

    private ResolvedScope mapResolvedScope(ResultSet resultSet, int rowNumber) throws SQLException {
        return new ResolvedScope(
                ScopeType.valueOf(resultSet.getString("scope_type")),
                resultSet.getObject("scope_id", UUID.class),
                resultSet.getString("name_en"),
                resultSet.getString("name_ar"));
    }
}
