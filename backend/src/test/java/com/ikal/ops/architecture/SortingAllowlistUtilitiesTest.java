package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.common.api.SortAllowlist;
import com.ikal.ops.common.api.SortDirection;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add sorting allowlist utilities.
 *
 * <p>SKB §9.5 — list endpoints must only sort by allowlisted fields.
 */
@Tag("unit")
class SortingAllowlistUtilitiesTest {

    private static final Path SORT_ALLOWLIST =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "SortAllowlist.java");
    private static final Path RESOLVED_SORT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "ResolvedSort.java");
    private static final Path ALLOWED_FIELD =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "AllowedSortField.java");
    private static final Path SORT_DIRECTION =
            Path.of("src", "main", "java", "com", "ikal", "ops", "common", "api", "SortDirection.java");
    private static final Path API_STANDARDS = Path.of("docs", "api", "API_STANDARDS.md");
    private static final Path COMMON_README = Path.of("docs", "modules", "common", "README.md");

    @Test
    void should_documentSortingAllowlistUtilities() throws IOException {
        String allowlist = Files.readString(SORT_ALLOWLIST, StandardCharsets.UTF_8);
        String resolved = Files.readString(RESOLVED_SORT, StandardCharsets.UTF_8);
        String field = Files.readString(ALLOWED_FIELD, StandardCharsets.UTF_8);
        String direction = Files.readString(SORT_DIRECTION, StandardCharsets.UTF_8);
        String standards = Files.readString(API_STANDARDS, StandardCharsets.UTF_8);
        String readme = Files.readString(COMMON_README, StandardCharsets.UTF_8);

        assertThat(allowlist)
                .contains("Add sorting allowlist utilities")
                .contains("requireField")
                .contains("toPageable")
                .contains("resolveAll");

        assertThat(resolved)
                .contains("Add sorting allowlist utilities")
                .contains("toSpringSort")
                .contains("toSqlOrderBy");

        assertThat(field)
                .contains("Add sorting allowlist utilities")
                .contains("propertyOrColumn")
                .contains("SAFE_NAME");

        assertThat(direction).contains("Add sorting allowlist utilities");

        assertThat(standards)
                .contains("### Sorting allowlist utilities (mandatory)")
                .contains("**Add sorting allowlist utilities.**")
                .contains("SortAllowlist")
                .contains("ResolvedSort")
                .contains("Allowlist only");

        assertThat(readme).contains("SortAllowlist").contains("ResolvedSort");
    }

    @Test
    void should_rejectUnlistedAndAcceptListedFieldsAtRuntime() {
        SortAllowlist sort = SortAllowlist.of("id", SortDirection.ASC, "id", "createdAt");
        assertThat(sort.resolve("id", "asc").propertyOrColumn()).isEqualTo("id");
        assertThatThrownBy(() -> sort.resolve("password", "asc"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not allowed");
    }
}
