package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CurrentUserResolverTest {

    @Test
    void requiresCollaborators() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        UserPermissionQueryService queryService = mock(UserPermissionQueryService.class);

        assertThatThrownBy(() -> new CurrentUserResolver(null, queryService))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jdbcTemplate is required");
        assertThatThrownBy(() -> new CurrentUserResolver(jdbcTemplate, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("queryService is required");
    }

    @Test
    void rejectsMissingAuthentication() {
        CurrentUserResolver resolver = new CurrentUserResolver(
                mock(JdbcTemplate.class),
                mock(UserPermissionQueryService.class));

        assertThatThrownBy(() -> resolver.resolve(null))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authentication is required");
    }

    @Test
    void rejectsUnsupportedAuthenticationPrincipal() {
        CurrentUserResolver resolver = new CurrentUserResolver(
                mock(JdbcTemplate.class),
                mock(UserPermissionQueryService.class));
        TestingAuthenticationToken authentication = new TestingAuthenticationToken("subject", "credentials");
        authentication.setAuthenticated(true);

        assertThatThrownBy(() -> resolver.resolve(authentication))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("JWT authentication is required");
    }

    @Test
    @SuppressWarnings("unchecked")
    void rejectsBearerAuthenticationWhenAccountIsNotActive() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), eq("disabled-subject")))
                .thenReturn(List.of());
        CurrentUserResolver resolver = new CurrentUserResolver(
                jdbcTemplate, mock(UserPermissionQueryService.class));
        Jwt jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("disabled-subject")
                .build();

        assertThatThrownBy(() -> resolver.resolve(new JwtAuthenticationToken(
                        jwt, List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("test")))))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Authenticated user is not registered or active");
    }

    @Test
    void activeUserLookupRequiresActiveAndNonDeletedAccount() throws Exception {
        var field = CurrentUserResolver.class.getDeclaredField("ACTIVE_USER_BY_SUBJECT_SQL");
        field.setAccessible(true);
        String sql = (String) field.get(null);

        assertThat(sql).contains("u.status = 'ACTIVE'");
        assertThat(sql).contains("u.deleted_at IS NULL");
        assertThat(sql).contains("ui.verified = true");
    }
}
