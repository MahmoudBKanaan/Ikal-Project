package com.ikal.ops.security;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class CurrentUserResolver {

    private static final String ACTIVE_USER_BY_SUBJECT_SQL = """
            SELECT u.id, u.ikal_company_id
            FROM user_identities ui
            JOIN app_users u ON u.id = ui.user_id
            WHERE ui.provider_subject = ?
              AND ui.verified = true
              AND u.status = 'ACTIVE'
              AND u.deleted_at IS NULL
            """;

    private final JdbcTemplate jdbcTemplate;
    private final UserPermissionQueryService queryService;

    public CurrentUserResolver(JdbcTemplate jdbcTemplate, UserPermissionQueryService queryService) {
        this.jdbcTemplate = Objects.requireNonNull(jdbcTemplate, "jdbcTemplate is required");
        this.queryService = Objects.requireNonNull(queryService, "queryService is required");
    }

    public CurrentUser currentUser() {
        return resolve(SecurityContextHolder.getContext().getAuthentication());
    }

    public CurrentUser resolve(Authentication authentication) {
        Jwt jwt = authenticatedJwt(authentication);
        return resolveSubject(jwt.getSubject());
    }

    public CurrentUser resolveSubject(String subject) {
        if (!StringUtils.hasText(subject)) {
            throw new AccessDeniedException("JWT subject is required");
        }

        ResolvedUser user = findActiveUser(subject.trim());
        Set<String> permissions = queryService.getEffectivePermissions(user.userId());
        Set<ResolvedScope> scopes = queryService.getResolvedScopes(user.userId());

        return new CurrentUser(user.userId(), user.ikalCompanyId(), subject.trim(), permissions, scopes);
    }

    private Jwt authenticatedJwt(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required");
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new AccessDeniedException("JWT authentication is required");
    }

    private ResolvedUser findActiveUser(String subject) {
        List<ResolvedUser> users = jdbcTemplate.query(ACTIVE_USER_BY_SUBJECT_SQL, this::mapResolvedUser, subject);
        if (users.size() != 1) {
            throw new AccessDeniedException("Authenticated user is not registered or active");
        }
        return users.getFirst();
    }

    private ResolvedUser mapResolvedUser(ResultSet resultSet, int rowNumber) throws SQLException {
        return new ResolvedUser(
                resultSet.getObject("id", UUID.class),
                resultSet.getObject("ikal_company_id", UUID.class));
    }

    private record ResolvedUser(UUID userId, UUID ikalCompanyId) {
    }
}
