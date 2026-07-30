package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class SensitiveAuditEventTestCoverageTest {
    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");
    private static final Path TEST = Path.of("src", "test", "java", "com", "ikal", "ops");
    private static final Pattern AUDIT_CALL = Pattern.compile(
            "\\b(?:auditService|audit|audits)\\.(record[A-Za-z0-9_]*)\\s*\\(");

    @Test
    void everySensitiveAuditCallHasBehavioralCoverageInOwningComponentTest() throws Exception {
        List<String> missing = new ArrayList<>();
        try (var sources = Files.walk(MAIN)) {
            for (Path source : sources.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (source.endsWith(Path.of("audit", "AuditService.java"))) {
                    continue;
                }
                String production = Files.readString(source, StandardCharsets.UTF_8);
                Set<String> auditMethods = auditMethods(production);
                if (auditMethods.isEmpty()) {
                    continue;
                }
                String component = source.getFileName().toString().replace(".java", "");
                Path test = findTest(component + "Test.java");
                if (test == null) {
                    missing.add(MAIN.relativize(source) + " requires " + component + "Test.java");
                    continue;
                }
                String coverage = Files.readString(test, StandardCharsets.UTF_8);
                for (String auditMethod : auditMethods) {
                    if (!coverage.contains(auditMethod + "(")) {
                        missing.add(TEST.relativize(test) + " must verify " + auditMethod);
                    }
                }
                if (auditMethods.contains("record")
                        && !coverage.contains("AuditCommand")
                        && !coverage.contains("verify(audit")
                        && !coverage.contains("verify(audits")) {
                    missing.add(TEST.relativize(test)
                            + " must capture or verify generic AuditCommand recording");
                }
            }
        }

        assertThat(missing)
                .as("every sensitive action must assert its service-owned audit event")
                .isEmpty();
    }

    private static Set<String> auditMethods(String source) {
        Set<String> methods = new LinkedHashSet<>();
        Matcher matcher = AUDIT_CALL.matcher(source);
        while (matcher.find()) {
            methods.add(matcher.group(1));
        }
        return methods;
    }

    private static Path findTest(String filename) throws Exception {
        try (var tests = Files.walk(TEST)) {
            return tests.filter(path -> path.getFileName().toString().equals(filename))
                    .findFirst().orElse(null);
        }
    }
}
