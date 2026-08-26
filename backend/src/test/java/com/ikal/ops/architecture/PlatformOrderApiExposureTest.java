package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PlatformOrderApiExposureTest {
    @Test
    void platformOrderModuleExposesOnlyDedicatedManagementAndSignedWebhookControllers() throws Exception {
        Path module = Path.of("src/main/java/com/ikal/ops/platformorder");
        try (Stream<Path> files = Files.walk(module)) {
            assertThat(files.filter(path -> path.toString().endsWith("Controller.java"))
                    .map(path -> path.getFileName().toString())
                    .sorted())
                    .containsExactly("PlatformOrderManagementController.java",
                            "PlatformOrderWebhookController.java");
        }
        try (Stream<Path> files = Files.walk(module)) {
            assertThat(files.filter(path -> path.toString().endsWith("Controller.java"))
                    .map(PlatformOrderApiExposureTest::read)
                    .filter(source -> source.contains("/api/v1/platform-orders")))
                    .allMatch(source -> source.contains("@PreAuthorize"));
        }
    }

    @Test
    void publicAndCustomerControllersDoNotReferencePlatformPayloadTypes() throws Exception {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java/com/ikal/ops"))) {
            assertThat(files.filter(path -> path.toString().endsWith("Controller.java"))
                    .map(PlatformOrderApiExposureTest::read)
                    .filter(source -> source.contains("/api/v1/public")
                            || source.contains("/api/v1/customer"))
                    .anyMatch(source -> source.contains("PlatformOrderPayload")
                            || source.contains("rawPayloadJson")
                            || source.contains("RestrictedRawPayloadReadService"))).isFalse();
        }
    }

    private static String read(Path path) {
        try {
            return Files.readString(path, StandardCharsets.UTF_8);
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }
}
