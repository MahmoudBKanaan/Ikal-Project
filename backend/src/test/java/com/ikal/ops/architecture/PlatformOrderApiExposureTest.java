package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class PlatformOrderApiExposureTest {
    @Test
    void platformOrderModuleHasNoUnauthenticatedHttpControllerBoundary() throws Exception {
        Path module = Path.of("src/main/java/com/ikal/ops/platformorder");
        try (Stream<Path> files = Files.walk(module)) {
            assertThat(files.filter(path -> path.toString().endsWith(".java"))
                    .map(PlatformOrderApiExposureTest::read)
                    .anyMatch(source -> source.contains("@RestController")
                            || source.contains("@Controller"))).isFalse();
        }
    }

    @Test
    void publicAndCustomerControllersDoNotReferencePlatformPayloadTypes() throws Exception {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java/com/ikal/ops"))) {
            assertThat(files.filter(path -> path.toString().endsWith("Controller.java"))
                    .map(PlatformOrderApiExposureTest::read)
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
