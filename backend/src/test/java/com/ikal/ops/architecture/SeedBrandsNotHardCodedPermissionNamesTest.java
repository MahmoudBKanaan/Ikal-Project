package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SeedBrandsNotHardCodedPermissionNamesTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final Path MIGRATIONS = Path.of("src/main/resources/db/migration");
    private static final Path BRAND_SERVICE =
            MAIN_JAVA.resolve("com/ikal/ops/brand/service/DefaultBrandService.java");
    private static final Pattern STRING_LITERAL = Pattern.compile("\"([^\"\\r\\n]+)\"");
    private static final Set<String> FORBIDDEN_NORMALIZED_IDENTITIES =
            Set.of("shhala", "shabab", "cheesypal", "luqma");

    @Test
    void productionPermissionCodeLiteralsNeverContainSeedBrandIdentities() throws IOException {
        for (Path source : javaSources()) {
            String content = Files.readString(source, StandardCharsets.UTF_8);
            Matcher literals = STRING_LITERAL.matcher(content);
            while (literals.find()) {
                String value = literals.group(1);
                if (looksLikePermissionCode(value)) {
                    assertNotBrandSpecific(value, source);
                }
            }
        }
    }

    @Test
    void seededPermissionCatalogNeverContainsBrandSpecificPermissionNames() throws IOException {
        for (Path seed : securitySeedMigrations()) {
            String sql = executableSql(seed);
            for (String quotedValue : singleQuotedValues(sql)) {
                assertNotBrandSpecific(quotedValue, seed);
            }
        }
    }

    @Test
    void brandAuthorizationUsesGenericResourcePermissionsAndDatabaseScope() throws IOException {
        String service = Files.readString(BRAND_SERVICE, StandardCharsets.UTF_8);

        assertThat(service)
                .contains("private static final String BRAND_READ = \"brand.read\"")
                .contains("private static final String BRAND_MANAGE = \"brand.manage\"")
                .contains("RequiredScope.brand(brand.getId())")
                .doesNotContain("brand.sh_hala", "brand.shabab", "brand.cheesy_pal", "brand.luqma");
    }

    private static boolean looksLikePermissionCode(String value) {
        return value.matches("[a-z][a-z0-9_]*(?:\\.[a-z0-9_]+)+");
    }

    private static void assertNotBrandSpecific(String value, Path source) {
        String normalized = value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        for (String identity : FORBIDDEN_NORMALIZED_IDENTITIES) {
            assertThat(normalized)
                    .as("Permission names must be generic; found brand identity %s in %s (%s)",
                            identity, source, value)
                    .doesNotContain(identity);
        }
    }

    private static List<String> singleQuotedValues(String sql) {
        Pattern literal = Pattern.compile("'([^']*)'");
        Matcher matcher = literal.matcher(sql);
        java.util.ArrayList<String> values = new java.util.ArrayList<>();
        while (matcher.find()) {
            values.add(matcher.group(1));
        }
        return values;
    }

    private static List<Path> javaSources() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN_JAVA)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".java")).toList();
        }
    }

    private static List<Path> securitySeedMigrations() throws IOException {
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            return files.filter(path -> path.getFileName().toString().matches("V\\d+__seed_security_.+\\.sql"))
                    .toList();
        }
    }

    private static String executableSql(Path migration) throws IOException {
        String sql = Files.readString(migration, StandardCharsets.UTF_8);
        sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
        return sql.replaceAll("(?m)--.*$", " ");
    }
}
