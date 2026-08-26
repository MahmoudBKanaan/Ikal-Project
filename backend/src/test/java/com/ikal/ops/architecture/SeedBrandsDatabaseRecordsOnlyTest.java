package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SeedBrandsDatabaseRecordsOnlyTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final Path MAIN_RESOURCES = Path.of("src/main/resources");
    private static final Path MIGRATIONS = MAIN_RESOURCES.resolve("db/migration");
    private static final Path CURRENT_BRAND_SEED = MIGRATIONS.resolve("V40__seed_organization_current_brands.sql");
    private static final List<Pattern> PORTFOLIO_IDENTITIES = List.of(
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])sh[’' _-]?hala(?![\\p{L}\\p{N}])"),
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])shabab(?![\\p{L}\\p{N}])"),
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])cheesypal(?![\\p{L}\\p{N}])"),
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])luqma(?![\\p{L}\\p{N}])"));

    @Test
    void currentBrandIdentitiesAreNotHardCodedInProductionJava() throws IOException {
        for (Path source : regularFilesUnder(MAIN_JAVA)) {
            assertNoPortfolioIdentity(source);
        }
    }

    @Test
    void currentBrandIdentitiesAreNotHardCodedInNonMigrationRuntimeResources() throws IOException {
        for (Path resource : regularFilesUnder(MAIN_RESOURCES)) {
            if (!resource.startsWith(MIGRATIONS) && isTextResource(resource)) {
                assertNoPortfolioIdentity(resource);
            }
        }
    }

    @Test
    void currentPortfolioIsInsertedOnlyByTheReviewedBrandSeedMigration() throws IOException {
        List<Path> brandInsertMigrations;
        try (Stream<Path> files = Files.list(MIGRATIONS)) {
            brandInsertMigrations = files.filter(Files::isRegularFile)
                    .filter(path -> executableSql(path).toLowerCase(Locale.ROOT).contains("insert into brands"))
                    .toList();
        }

        assertThat(brandInsertMigrations).containsExactly(CURRENT_BRAND_SEED);

        String seed = executableSql(CURRENT_BRAND_SEED);
        assertThat(seed)
                .contains("'SH’Hala'", "'SHabab'", "'CheesyPal'", "'Luqma'")
                .contains("'SHHALA'", "'SHABAB'", "'CHEESYPAL'", "'LUQMA'")
                .contains("INSERT INTO brands")
                .contains("ON CONFLICT (brand_code) DO UPDATE SET");
    }

    private static void assertNoPortfolioIdentity(Path file) throws IOException {
        String content = Files.readString(file, StandardCharsets.UTF_8);
        for (Pattern identity : PORTFOLIO_IDENTITIES) {
            assertThat(identity.matcher(content).find())
                    .as("Brand identities are database records only; found %s in %s", identity, file)
                    .isFalse();
        }
    }

    private static List<Path> regularFilesUnder(Path root) throws IOException {
        try (Stream<Path> files = Files.walk(root)) {
            return files.filter(Files::isRegularFile).toList();
        }
    }

    private static boolean isTextResource(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return Stream.of(".yml", ".yaml", ".properties", ".json", ".html", ".css", ".js",
                        ".xml", ".md", ".txt")
                .anyMatch(name::endsWith);
    }

    private static String executableSql(Path migration) {
        try {
            String sql = Files.readString(migration, StandardCharsets.UTF_8);
            sql = sql.replaceAll("(?s)/\\*.*?\\*/", " ");
            return sql.replaceAll("(?m)--.*$", " ");
        } catch (IOException exception) {
            throw new IllegalStateException("Cannot read migration " + migration, exception);
        }
    }
}
