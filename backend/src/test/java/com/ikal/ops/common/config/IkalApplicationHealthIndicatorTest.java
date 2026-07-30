package com.ikal.ops.common.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.Status;

class IkalApplicationHealthIndicatorTest {

    @Test
    void reportsApplicationHealthForActuatorEndpoint() {
        IkalApplicationHealthIndicator indicator = new IkalApplicationHealthIndicator();

        Health health = indicator.health();

        assertThat(health.getStatus()).isEqualTo(Status.UP);
        assertThat(health.getDetails())
                .containsEntry("application", "ikal-ops-backend")
                .containsEntry("architecture", "modular-monolith");
    }
}
