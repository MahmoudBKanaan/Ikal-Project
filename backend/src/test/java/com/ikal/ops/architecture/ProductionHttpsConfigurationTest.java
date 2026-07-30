package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ProductionHttpsConfigurationTest {

    private static final Path PRODUCTION_CONFIG =
            Path.of("src", "main", "resources", "application-production.yml");

    @Test
    void productionRequiresHttpsAndProcessesIngressForwardedHeaders() throws IOException {
        String production = Files.readString(PRODUCTION_CONFIG, StandardCharsets.UTF_8);

        assertThat(production)
                .contains("require-https: true")
                .contains("forward-headers-strategy: framework");
    }
}
