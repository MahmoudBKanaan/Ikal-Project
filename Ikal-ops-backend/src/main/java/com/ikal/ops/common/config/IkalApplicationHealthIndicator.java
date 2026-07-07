package com.ikal.ops.common.config;

import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.info.BuildProperties;
import org.springframework.stereotype.Component;

@Component
public class IkalApplicationHealthIndicator implements HealthIndicator {

    private static final String APPLICATION_NAME = "ikal-ops-backend";

    private final BuildProperties buildProperties;

    public IkalApplicationHealthIndicator() {
        this(null);
    }

    public IkalApplicationHealthIndicator(BuildProperties buildProperties) {
        this.buildProperties = buildProperties;
    }

    @Override
    public Health health() {
        Health.Builder builder = Health.up()
                .withDetail("application", APPLICATION_NAME)
                .withDetail("architecture", "modular-monolith");

        if (buildProperties != null) {
            builder.withDetail("version", buildProperties.getVersion());
        }

        return builder.build();
    }
}
