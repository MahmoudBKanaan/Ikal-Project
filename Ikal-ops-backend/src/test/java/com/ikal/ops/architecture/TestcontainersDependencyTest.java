package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;

class TestcontainersDependencyTest {

    @Test
    void testcontainersCorePostgresAndJunitIntegrationAreAvailable() {
        assertThat(GenericContainer.class.getPackageName()).isEqualTo("org.testcontainers.containers");
        assertThat(PostgreSQLContainer.class.getPackageName()).isEqualTo("org.testcontainers.containers");
        assertThat(Testcontainers.class.getPackageName()).isEqualTo("org.testcontainers.junit.jupiter");
    }
}
