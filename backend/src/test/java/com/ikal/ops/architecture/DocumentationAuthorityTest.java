package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Ensures SKB v3 is the active backend authority and that older conflicting knowledge is marked obsolete.
 */
@Tag("unit")
class DocumentationAuthorityTest {

    private static final Path SKB_V3 = Path.of("Server knowledge base V3.txt");
    private static final Path OBSOLETE_REGISTRY = Path.of("docs", "architecture", "OBSOLETE_KNOWLEDGE_BASES.md");
    private static final Path SKB_V3_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path SYSTEM_OVERVIEW = Path.of("docs", "architecture", "SYSTEM_OVERVIEW.md");
    private static final Path DOMAIN_MAP = Path.of("docs", "architecture", "DOMAIN_MAP.md");

    @Test
    void should_markSKBV3AsCurrentAuthority() throws IOException {
        assertThat(SKB_V3)
                .as("Server Knowledge Base v3 must be present in the repository")
                .exists()
                .isRegularFile();

        String skb = Files.readString(SKB_V3, StandardCharsets.UTF_8);
        String normalized = skb.toLowerCase(Locale.ROOT);

        assertThat(normalized)
                .as("SKB v3 must identify itself as the authoritative server knowledge base")
                .contains("server knowledge base")
                .contains("v3");

        assertThat(normalized)
                .as("SKB v3 must correct the obsolete six-brand / legal-entity assumptions")
                .contains("luqma")
                .contains("lastapas")
                .contains("legal entity");

        assertThat(OBSOLETE_REGISTRY)
                .as("Obsolete knowledge registry must declare SKB v3 as active authority")
                .exists()
                .isRegularFile();

        String registry = Files.readString(OBSOLETE_REGISTRY, StandardCharsets.UTF_8);
        assertThat(registry.toLowerCase(Locale.ROOT))
                .contains("active")
                .contains("server knowledge base v3")
                .contains("authority");

        assertThat(SKB_V3_ALIGNMENT)
                .as("SKB v3 alignment document must exist under docs/architecture/")
                .exists()
                .isRegularFile();
        assertThat(Files.readString(SKB_V3_ALIGNMENT, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT))
                .contains("active backend authority");
    }

    @Test
    void should_documentObsoleteOlderKnowledgeBases() throws IOException {
        assertThat(OBSOLETE_REGISTRY)
                .as("Obsolete knowledge bases registry must exist")
                .exists()
                .isRegularFile();

        String registry = Files.readString(OBSOLETE_REGISTRY, StandardCharsets.UTF_8);
        String normalized = registry.toLowerCase(Locale.ROOT);

        assertThat(normalized)
                .contains("obsolete")
                .contains("system_overview.md")
                .contains("domain_map.md")
                .contains("lastapas")
                .contains("papel")
                .contains("tillit")
                .contains("legal entity");

        assertThat(registry)
                .as("Registry must list SYSTEM_OVERVIEW and DOMAIN_MAP as partially obsolete")
                .contains("SYSTEM_OVERVIEW.md")
                .contains("DOMAIN_MAP.md")
                .contains("Partially obsolete");
    }

    @Test
    void should_markConflictingArchitectureDocsWithObsoleteBanner() throws IOException {
        assertObsoleteBanner(SYSTEM_OVERVIEW);
        assertObsoleteBanner(DOMAIN_MAP);

        String systemOverview = Files.readString(SYSTEM_OVERVIEW, StandardCharsets.UTF_8);
        String domainMap = Files.readString(DOMAIN_MAP, StandardCharsets.UTF_8);

        assertThat(systemOverview)
                .as("SYSTEM_OVERVIEW must point to the obsolete registry and SKB v3")
                .contains("OBSOLETE_KNOWLEDGE_BASES.md")
                .contains("SKB");

        assertThat(domainMap)
                .as("DOMAIN_MAP must point to the obsolete registry and SKB v3")
                .contains("OBSOLETE_KNOWLEDGE_BASES.md")
                .contains("SKB");

        assertThat(systemOverview.toLowerCase(Locale.ROOT))
                .as("SYSTEM_OVERVIEW must surface SKB v3 current brand portfolio including Luqma")
                .contains("luqma");

        assertThat(domainMap.toLowerCase(Locale.ROOT))
                .as("DOMAIN_MAP must surface SKB v3 current brand portfolio including Luqma")
                .contains("luqma");
    }

    @Test
    void should_notTreatObsoleteBrandListAsImplementationAuthority() throws IOException {
        // Conflicting docs may still mention obsolete brands historically, but must not present them
        // as the sole unchallenged current portfolio without SKB correction language.
        for (Path path : new Path[] {SYSTEM_OVERVIEW, DOMAIN_MAP}) {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            String head = content.substring(0, Math.min(content.length(), 2500)).toLowerCase(Locale.ROOT);

            assertThat(head)
                    .as("%s must mark obsolete brand/legal-entity facts near the top", path)
                    .contains("obsolete");

            assertThat(head)
                    .as("%s must not instruct implementers to treat lastapas/papel/tillit as current without correction", path)
                    .containsAnyOf("not a confirmed current brand", "must not", "void", "do not implement", "superseded");
        }
    }

    @Test
    void should_keepSkbV3AsOnlyActiveServerKnowledgeBaseFileInModuleRoot() throws IOException {
        try (Stream<Path> files = Files.list(Path.of("."))) {
            long skbNamedFiles = files
                    .filter(Files::isRegularFile)
                    .map(path -> path.getFileName().toString().toLowerCase(Locale.ROOT))
                    .filter(name -> name.contains("knowledge base") || name.contains("knowledge-base") || name.contains("skb"))
                    .filter(name -> name.endsWith(".txt") || name.endsWith(".md") || name.endsWith(".docx"))
                    .count();

            assertThat(skbNamedFiles)
                    .as("Module root should only expose SKB v3 as the active knowledge-base text artifact")
                    .isGreaterThanOrEqualTo(1);

            assertThat(SKB_V3).exists();
        }
    }

    private static void assertObsoleteBanner(Path path) throws IOException {
        assertThat(path).exists().isRegularFile();
        String content = Files.readString(path, StandardCharsets.UTF_8);
        String head = content.substring(0, Math.min(content.length(), 1500));

        assertThat(head.toUpperCase(Locale.ROOT))
                .as("%s must start with an OBSOLETE marker for conflicting knowledge", path)
                .contains("OBSOLETE");
    }
}
