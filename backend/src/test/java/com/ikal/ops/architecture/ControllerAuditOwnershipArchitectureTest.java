package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ControllerAuditOwnershipArchitectureTest {
    private static final Path MAIN_SOURCE = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final List<String> FORBIDDEN = List.of(
            "com.ikal.ops.audit.AuditService",
            "com.ikal.ops.audit.AuditCommand",
            "new AuditCommand(",
            "auditService.record(");

    @Test
    void businessControllersCannotCreateAuditEventsDirectly() throws Exception {
        List<String> violations = new ArrayList<>();
        try (var files = Files.walk(MAIN_SOURCE)) {
            for (Path controller : files
                    .filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .filter(path -> !path.endsWith(Path.of("audit", "api", "AuditController.java")))
                    .toList()) {
                String source = Files.readString(controller, StandardCharsets.UTF_8);
                for (String forbidden : FORBIDDEN) {
                    if (source.contains(forbidden)) {
                        violations.add(MAIN_SOURCE.relativize(controller) + " uses " + forbidden);
                    }
                }
            }
        }

        assertThat(violations)
                .as("business services must own audit-event creation")
                .isEmpty();
    }
}
