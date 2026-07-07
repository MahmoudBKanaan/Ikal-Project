package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.TestingAuthenticationToken;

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
}
