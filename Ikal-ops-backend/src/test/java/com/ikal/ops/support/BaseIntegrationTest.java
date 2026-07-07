package com.ikal.ops.support;

import org.junit.jupiter.api.Tag;
import org.springframework.test.context.ActiveProfiles;

@Tag("integration")
@ActiveProfiles("test")
public abstract class BaseIntegrationTest extends PostgresTestcontainersSupport {

    protected String postgresJdbcUrl() {
        return POSTGRES.getJdbcUrl();
    }

    protected String postgresUsername() {
        return POSTGRES.getUsername();
    }

    protected String postgresPassword() {
        return POSTGRES.getPassword();
    }
}
