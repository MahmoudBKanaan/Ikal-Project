package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class UserPermissionQueryServiceTest {

    @Test
    void requiresJdbcTemplate() {
        assertThatThrownBy(() -> new UserPermissionQueryService(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("jdbcTemplate is required");
    }
}
