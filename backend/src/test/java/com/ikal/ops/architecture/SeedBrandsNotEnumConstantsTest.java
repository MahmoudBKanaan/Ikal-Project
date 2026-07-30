package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SeedBrandsNotEnumConstantsTest {

    private static final Path MAIN_JAVA = Path.of("src/main/java");
    private static final List<Pattern> FORBIDDEN_ENUM_IDENTITIES = List.of(
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])SH[’'_ -]*HALA(?![\\p{L}\\p{N}])"),
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])SHABAB(?![\\p{L}\\p{N}])"),
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])CHEESY[_ -]*PAL(?![\\p{L}\\p{N}])"),
            Pattern.compile("(?iu)(?<![\\p{L}\\p{N}])LUQMA(?![\\p{L}\\p{N}])"));

    @Test
    void noProductionEnumContainsSeedBrandIdentityConstants() throws IOException {
        for (Path enumSource : productionEnumSources()) {
            String source = Files.readString(enumSource, StandardCharsets.UTF_8);
            for (Pattern brandIdentity : FORBIDDEN_ENUM_IDENTITIES) {
                assertThat(brandIdentity.matcher(source).find())
                        .as("Seed brands are database records, not enum constants: %s in %s", brandIdentity, enumSource)
                        .isFalse();
            }
        }
    }

    @Test
    void brandEnumsRepresentClassificationAndLifecycleOnly() throws IOException {
        assertEnumConstants("brand/domain/BrandType.java", "RESTAURANT", "CLOUD");
        assertEnumConstants("brand/domain/BrandPositioning.java", "CORE", "VALUE", "PREMIUM");
        assertEnumConstants("brand/domain/BrandStatus.java", "ACTIVE", "INACTIVE");
    }

    private static List<Path> productionEnumSources() throws IOException {
        try (Stream<Path> files = Files.walk(MAIN_JAVA)) {
            return files.filter(path -> path.getFileName().toString().endsWith(".java"))
                    .filter(path -> {
                        try {
                            return Files.readString(path, StandardCharsets.UTF_8).contains(" enum ");
                        } catch (IOException exception) {
                            throw new IllegalStateException("Cannot inspect " + path, exception);
                        }
                    })
                    .toList();
        }
    }

    private static void assertEnumConstants(String relativePath, String... expectedConstants) throws IOException {
        Path enumSource = MAIN_JAVA.resolve("com/ikal/ops").resolve(relativePath);
        String source = Files.readString(enumSource, StandardCharsets.UTF_8);

        assertThat(enumSource).exists().isRegularFile();
        assertThat(source).contains(expectedConstants);
        for (Pattern brandIdentity : FORBIDDEN_ENUM_IDENTITIES) {
            assertThat(brandIdentity.matcher(source).find()).isFalse();
        }
    }
}
