package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ManagementSpaObjectStorageCorsConfigurationTest {

    @Test
    void developmentObjectStorageAllowsBothManagementSpaOrigins() throws IOException {
        assertManagementSpaOrigins(Files.readString(Path.of("docker-compose.yml")));
        assertManagementSpaOrigins(Files.readString(Path.of(".env.dev.example")));
    }

    private static void assertManagementSpaOrigins(String configuration) {
        assertThat(configuration)
                .contains("http://localhost:6002")
                .contains("http://127.0.0.1:6002");
    }
}
