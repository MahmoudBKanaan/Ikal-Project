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

/** Guards the SKB rule that full payroll remains outside the MVP until explicitly started. */
@Tag("unit")
class PayrollMvpBoundaryArchitectureTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Path PAYROLL_PACKAGE =
            MAIN_JAVA.resolve(Path.of("com", "ikal", "ops", "payroll"));
    private static final Path MIGRATIONS = Path.of("src", "main", "resources", "db", "migration");

    private static final Pattern PAYROLL_ROUTE = Pattern.compile(
            "@RequestMapping\\s*\\(.*?/payroll|@(Get|Post|Put|Patch|Delete)Mapping\\s*\\(.*?/payroll",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern FULL_PAYROLL_TABLE = Pattern.compile(
            "create\\s+table(?:\\s+if\\s+not\\s+exists)?\\s+(?:[a-z0-9_]+\\.)?"
                    + "(salary_profiles?|payroll_runs?|payroll_run_lines?|advance_payment_requests?"
                    + "|end_of_service_calculations?)\\b",
            Pattern.CASE_INSENSITIVE);

    @Test
    void payrollPackageMustRemainAPlanningOnlyPlaceholder() throws IOException {
        List<String> implementationFiles;
        try (Stream<Path> paths = Files.walk(PAYROLL_PACKAGE)) {
            implementationFiles = paths
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(path -> !path.getFileName().toString().equals("package-info.java"))
                    .map(PAYROLL_PACKAGE::relativize)
                    .map(Path::toString)
                    .sorted()
                    .toList();
        }

        assertThat(implementationFiles)
                .as("Payroll is post-MVP; only package-info.java placeholders are allowed")
                .isEmpty();
    }

    @Test
    void mvpMustNotExposePayrollRestEndpoints() throws IOException {
        List<String> payrollEndpoints = matchingFiles(MAIN_JAVA, PAYROLL_ROUTE);

        assertThat(payrollEndpoints)
                .as("Payroll REST APIs must not be exposed until the module is explicitly started")
                .isEmpty();
    }

    @Test
    void mvpMustNotCreateFullPayrollSchema() throws IOException {
        List<String> payrollSchemaMigrations = matchingFiles(MIGRATIONS, FULL_PAYROLL_TABLE);

        assertThat(payrollSchemaMigrations)
                .as("MVP migrations must not create the SKB post-MVP payroll entities")
                .isEmpty();
    }

    @Test
    void payrollPlaceholderMustDocumentTheExplicitStartBoundary() throws IOException {
        String packageInfo = Files.readString(
                        PAYROLL_PACKAGE.resolve("package-info.java"), StandardCharsets.UTF_8)
                .toLowerCase(Locale.ROOT);

        assertThat(packageInfo)
                .contains("post-mvp")
                .contains("structural placeholder only")
                .contains("unless explicitly instructed to start this module")
                .contains("forbidden now: production features");
    }

    private static List<String> matchingFiles(Path root, Pattern forbiddenPattern) throws IOException {
        List<String> matches = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path path : paths.filter(Files::isRegularFile).toList()) {
                String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);
                if (!fileName.endsWith(".java") && !fileName.endsWith(".sql")) {
                    continue;
                }
                String content = Files.readString(path, StandardCharsets.UTF_8);
                if (forbiddenPattern.matcher(content).find()) {
                    matches.add(root.relativize(path).toString().replace('\\', '/'));
                }
            }
        }
        return matches;
    }
}
