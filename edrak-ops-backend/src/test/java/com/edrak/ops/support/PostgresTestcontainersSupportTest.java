package com.edrak.ops.support;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PostgresTestcontainersSupportTest extends PostgresTestcontainersSupport {

    @Test
    void postgresContainerStartsForFutureIntegrationTests() {
        assertThat(POSTGRES.isRunning()).isTrue();
        assertThat(POSTGRES.getJdbcUrl()).startsWith("jdbc:postgresql:");
    }
}
