package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;

class UserPermissionQueryServiceTest {

    @Test
    void effectivePermissionsExcludeRemovedAssignmentsAndInactiveRoles() {
        JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
        UUID userId = UUID.randomUUID();
        when(jdbcTemplate.queryForList(anyString(), eq(String.class), eq(userId)))
                .thenReturn(List.of("orders.order.read"));

        new UserPermissionQueryService(jdbcTemplate).getEffectivePermissions(userId);

        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).queryForList(sql.capture(), eq(String.class), eq(userId));
        assertThat(sql.getValue())
                .contains("ur.deleted_at IS NULL")
                .contains("r.deleted_at IS NULL")
                .contains("r.status = 'ACTIVE'")
                .contains("rp.deleted_at IS NULL")
                .contains("p.deleted_at IS NULL");
    }

    @Test
    void requiresJdbcTemplate() {
        assertThatThrownBy(() -> new UserPermissionQueryService(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jdbcTemplate is required");
    }
}
