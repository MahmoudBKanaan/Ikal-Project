package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Guards SKB v3 section 9.5: every added bulk export is permissioned and audited. */
@Tag("unit")
class BulkExportAuditArchitectureTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Pattern CONCRETE_EXPORT_SERVICE = Pattern.compile(
            "class\\s+\\w*ExportService\\b");
    private static final Pattern EXPORT_CONTROLLER = Pattern.compile(
            "class\\s+\\w*ExportController\\b");

    @Test
    void concreteBulkExportServicesMustRecordSanitizedBulkExportAudit() throws IOException {
        List<String> missingAudit = new ArrayList<>();

        for (Path file : javaFiles()) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            if (CONCRETE_EXPORT_SERVICE.matcher(source).find()
                    && !source.contains("recordBulkExport(")) {
                missingAudit.add(relative(file));
            }
        }

        assertThat(missingAudit)
                .as("Every concrete *ExportService must call AuditService.recordBulkExport: %s",
                        missingAudit)
                .isEmpty();
    }

    @Test
    void bulkExportControllersMustRequireAnExportPermission() throws IOException {
        List<String> missingPermission = new ArrayList<>();

        for (Path file : javaFiles()) {
            String source = Files.readString(file, StandardCharsets.UTF_8);
            if (EXPORT_CONTROLLER.matcher(source).find()) {
                String normalized = source.toLowerCase(Locale.ROOT);
                if (!normalized.contains("@preauthorize")
                        || !normalized.contains(".export")) {
                    missingPermission.add(relative(file));
                }
            }
        }

        assertThat(missingPermission)
                .as("Every *ExportController must require a dedicated *.export authority: %s",
                        missingPermission)
                .isEmpty();
    }

    @Test
    void currentCustomerExportUsesTheCentralAuditBoundary() throws IOException {
        String source = Files.readString(MAIN_JAVA.resolve(Path.of(
                "com", "ikal", "ops", "customer", "service",
                "DefaultCustomerExportService.java")), StandardCharsets.UTF_8);

        assertThat(source)
                .contains("permissionPolicy.requireExport(user)")
                .contains("audit.recordBulkExport(")
                .contains("\"CUSTOMERS\",")
                .contains("\"CSV\",")
                .contains("rows.size()")
                .doesNotContain("recordExport(");
        assertThat(source.indexOf("permissionPolicy.requireExport(user)"))
                .isLessThan(source.indexOf("audit.recordBulkExport("));
    }

    private static List<Path> javaFiles() throws IOException {
        try (Stream<Path> paths = Files.walk(MAIN_JAVA)) {
            return paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .toList();
        }
    }

    private static String relative(Path file) {
        return MAIN_JAVA.relativize(file).toString().replace('\\', '/');
    }
}
