package com.ikal.ops.demo;

import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.oauth2.jwt.BadJwtException;

class DemoConfigurationTest {
    @Test
    void rejectsBearerTokensWithoutContactingAnIssuer() {
        var environment = new MockEnvironment();
        environment.setActiveProfiles("demo");
        var decoder = new DemoConfiguration().demoJwtDecoder(environment);
        assertThrows(BadJwtException.class, () -> decoder.decode("anything"));
    }

    @Test
    void refusesMixedProfiles() {
        for (String other : new String[]{"dev", "local", "production", "staging"}) {
            var environment = new MockEnvironment();
            environment.setActiveProfiles("demo", other);
            assertThrows(IllegalStateException.class,
                    () -> new DemoConfiguration().demoJwtDecoder(environment));
        }
    }

    @Test
    void disabledPushDoesNotClaimDelivery() {
        assertThrows(IllegalStateException.class,
                () -> new DemoConfiguration().demoDisabledPushGateway().deliver(null));
    }
}
