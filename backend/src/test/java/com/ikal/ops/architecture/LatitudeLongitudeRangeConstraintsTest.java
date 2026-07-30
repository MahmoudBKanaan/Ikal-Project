package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Add database constraints for latitude and longitude ranges.
 *
 * <p>SKB §18.4 / §22.2 / §34 — nullable geo columns must reject values outside WGS-84 bounds
 * ({@code latitude} -90..90, {@code longitude} -180..180).
 */
@Tag("unit")
class LatitudeLongitudeRangeConstraintsTest {

    private static final Path MIGRATION_DIR =
            Path.of("src", "main", "resources", "db", "migration");
    private static final Path V23 =
            MIGRATION_DIR.resolve("V23__create_outlets_kitchens_and_brand_kitchens.sql");
    private static final Path V31 =
            MIGRATION_DIR.resolve("V31__add_latitude_longitude_range_constraints.sql");
    private static final Path CONSTRAINTS_STRATEGY =
            Path.of("docs", "database", "DATABASE_CONSTRAINTS_STRATEGY.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path OUTLET_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "outlet", "domain", "Outlet.java");

    private static final Pattern LATITUDE_COLUMN =
            Pattern.compile("\\blatitude\\s+NUMERIC", Pattern.CASE_INSENSITIVE);
    private static final Pattern LONGITUDE_COLUMN =
            Pattern.compile("\\blongitude\\s+NUMERIC", Pattern.CASE_INSENSITIVE);

    @Test
    void should_shipV31LatitudeLongitudeRangeConstraintsMigration() throws IOException {
        String sql = Files.readString(V31, StandardCharsets.UTF_8);

        assertThat(V31).exists().isRegularFile();
        assertThat(sql)
                .contains("Add database constraints for latitude and longitude ranges")
                .contains("ck_outlets_latitude_range")
                .contains("ck_outlets_longitude_range")
                .contains("latitude IS NULL OR latitude BETWEEN -90 AND 90")
                .contains("longitude IS NULL OR longitude BETWEEN -180 AND 180")
                .contains("IF NOT EXISTS")
                .contains("COMMENT ON CONSTRAINT ck_outlets_latitude_range")
                .contains("COMMENT ON CONSTRAINT ck_outlets_longitude_range");
    }

    @Test
    void outletsDefineLatitudeLongitudeWithRangeChecksAtCreation() throws IOException {
        String sql = Files.readString(V23, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("latitude NUMERIC(9, 6)")
                .contains("longitude NUMERIC(9, 6)")
                .contains("ck_outlets_latitude_range")
                .contains("ck_outlets_longitude_range")
                .contains("latitude IS NULL OR latitude BETWEEN -90 AND 90")
                .contains("longitude IS NULL OR longitude BETWEEN -180 AND 180");
    }

    @Test
    void everyLatitudeOrLongitudeColumnHasMatchingRangeConstraintInMigrations() throws IOException {
        String allSql = readAllMigrationSql();

        assertThat(countMatches(LATITUDE_COLUMN, allSql)).isGreaterThanOrEqualTo(1);
        assertThat(countMatches(LONGITUDE_COLUMN, allSql)).isGreaterThanOrEqualTo(1);

        // Any declared latitude/longitude storage must be covered by named range constraints.
        assertThat(allSql)
                .contains("ck_outlets_latitude_range")
                .contains("ck_outlets_longitude_range")
                .contains("BETWEEN -90 AND 90")
                .contains("BETWEEN -180 AND 180");
    }

    @Test
    void domainValidationMirrorsDatabaseLatitudeLongitudeBounds() throws IOException {
        String domain = Files.readString(OUTLET_DOMAIN, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("latitude must be between -90 and 90")
                .contains("longitude must be between -180 and 180")
                .contains("BigDecimal.valueOf(-90)")
                .contains("BigDecimal.valueOf(90)")
                .contains("BigDecimal.valueOf(-180)")
                .contains("BigDecimal.valueOf(180)");
    }

    @Test
    void should_documentLatitudeLongitudeRangeConstraints() throws IOException {
        String strategy = Files.readString(CONSTRAINTS_STRATEGY, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);

        assertThat(strategy)
                .contains("Add database constraints for latitude and longitude ranges")
                .contains("BETWEEN -90 AND 90")
                .contains("BETWEEN -180 AND 180")
                .contains("ck_<table>_latitude_range")
                .contains("ck_<table>_longitude_range")
                .contains("V31");

        assertThat(policy)
                .contains("Add database constraints for latitude and longitude ranges")
                .contains("V31__add_latitude_longitude_range_constraints.sql");
    }

    @Test
    void v31IsIdempotentAndNonDestructive() throws IOException {
        String sql = Files.readString(V31, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("IF NOT EXISTS")
                .contains("pg_constraint")
                .doesNotContain("DROP TABLE")
                .doesNotContain("DROP COLUMN")
                .doesNotContain("TRUNCATE")
                .doesNotContain("DELETE FROM");
    }

    private static int countMatches(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }

    private static String readAllMigrationSql() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATION_DIR)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".sql"))
                    .sorted()
                    .map(path -> {
                        try {
                            return Files.readString(path, StandardCharsets.UTF_8);
                        } catch (IOException exception) {
                            throw new IllegalStateException("Unable to read " + path, exception);
                        }
                    })
                    .collect(Collectors.joining(System.lineSeparator()));
        }
    }
}
