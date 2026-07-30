package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Driver;
import org.junit.jupiter.api.Test;

class PostgreSqlDriverDependencyTest {

    @Test
    void postgreSqlJdbcDriverIsAvailableForRuntimeConnections() throws Exception {
        Driver driver = (Driver) Class.forName("org.postgresql.Driver")
                .getDeclaredConstructor()
                .newInstance();

        assertThat(driver.acceptsURL("jdbc:postgresql://localhost:5432/ikal_ops")).isTrue();
    }
}
