package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards presence and core content of {@code docs/architecture/SKB_V3_ALIGNMENT.md}.
 */
@Tag("unit")
class SKBV3AlignmentDocumentationTest {

    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path SKB_V3 = Path.of("Server knowledge base V3.txt");
    private static final Path OBSOLETE_REGISTRY = Path.of("docs", "architecture", "OBSOLETE_KNOWLEDGE_BASES.md");
    private static final Path README = Path.of("README.md");

    @Test
    void should_addSkbV3AlignmentDocumentUnderDocsArchitecture() throws IOException {
        assertThat(ALIGNMENT_DOC)
                .as("SKB_V3_ALIGNMENT.md must exist at docs/architecture/SKB_V3_ALIGNMENT.md")
                .exists()
                .isRegularFile();

        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);

        assertThat(content)
                .as("Alignment doc must identify itself")
                .contains("SKB v3 Alignment")
                .containsIgnoringCase("purpose");

        assertThat(content.length())
                .as("Alignment doc must be a substantive architecture document, not an empty stub")
                .isGreaterThan(500);
    }

    @Test
    void should_declareSkbV3AsActiveBackendAuthorityInAlignmentDoc() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(content)
                .as("Alignment doc must include an Active backend authority section")
                .contains("## Active backend authority");

        assertThat(normalized)
                .as("Alignment doc must state that SKB v3 is the active backend authority")
                .contains("active backend authority")
                .contains("server knowledge base v3")
                .contains("server knowledge base v3 (skb v3) is the active backend authority");

        assertThat(normalized)
                .as("Alignment doc must mark SKB v3 status as ACTIVE")
                .contains("**active**")
                .contains("canonical file");

        assertThat(content)
                .as("Alignment doc must reference the SKB v3 source file as canonical authority")
                .contains("Server knowledge base V3.txt");

        assertThat(normalized)
                .as("Alignment doc must state it does not outrank SKB v3")
                .contains("does **not** outrank skb v3")
                .contains("skb v3 wins");

        assertThat(SKB_V3)
                .as("Referenced SKB v3 source file must exist")
                .exists()
                .isRegularFile();
    }

    @Test
    void should_documentWhatIsNotActiveBackendAuthority() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = content.toLowerCase(Locale.ROOT);

        assertThat(content)
                .as("Alignment doc must define what is not the active backend authority")
                .contains("### What is not the active backend authority");

        assertThat(normalized)
                .contains("pre-v3")
                .contains("obsolete")
                .contains("system_overview.md")
                .contains("domain_map.md")
                .contains("frontend");
    }

    @Test
    void should_linkAlignmentDocToObsoleteRegistryAndSkbSource() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);

        assertThat(content)
                .contains("OBSOLETE_KNOWLEDGE_BASES.md")
                .contains("REPOSITORY_RULES.md");

        assertThat(OBSOLETE_REGISTRY)
                .as("Linked obsolete registry must exist")
                .exists()
                .isRegularFile();
    }

    @Test
    void should_includeSkbCorrectedBrandAndLegalEntitySummary() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(normalized)
                .as("Alignment doc must list SKB-corrected current brands")
                .contains("sh'hala")
                .contains("shabab")
                .contains("cheesypal")
                .contains("luqma");

        assertThat(normalized)
                .as("Alignment doc must forbid obsolete brands as current")
                .contains("lastapas")
                .contains("papel")
                .contains("tillit");

        assertThat(normalized)
                .as("Alignment doc must state legal entities are not the same thing as brands")
                .contains("legal entities are not the same thing as brands");
    }

    @Test
    void should_declareLegalEntitiesAreNotTheSameThingAsBrands() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include Legal entity vs brand section")
                .contains("## Legal entity vs brand (SKB-corrected)");

        assertThat(normalized)
                .as("Alignment doc must state the mandatory legal-entity vs brand distinction")
                .contains("legal entities are not the same thing as brands");

        assertThat(normalized)
                .as("Distinction must separate commercial brand from legal/tax identity")
                .contains("commercial identity")
                .contains("legal/tax/accounting identity")
                .contains("optional association")
                .contains("not identity equality");

        assertThat(normalized)
                .as("Source and status must mark the corrected model active under SKB")
                .contains("skb v3 §1.3")
                .contains("**active** corrected model")
                .contains("every brand is its own legal entity");
    }

    @Test
    void should_documentWhatLegalEntityVsBrandDistinctionMeansAndObsoleteModel() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must define meaning, correct relationship, and obsolete model")
                .contains("### What this distinction means")
                .contains("### Correct relationship (summary)")
                .contains("### Obsolete model (do not implement)")
                .contains("### Implementation reminder");

        assertThat(normalized)
                .as("Distinction must forbid synonym modeling and forced 1:1 brand=LE assumptions")
                .contains("do **not** model `legalentity` as a synonym for `brand`")
                .contains("do **not** require every brand to have a legal entity")
                .contains("do **not** assume one brand always maps to exactly one legal entity");

        assertThat(normalized)
                .as("Correct relationship must allow multi-brand ownership and optional brand→LE link")
                .contains("one brand or multiple brands")
                .contains("a brand may optionally link to one legal entity")
                .contains("without code changes");

        assertThat(normalized)
                .as("Obsolete model table must void every-brand-is-its-own-LE")
                .contains("obsolete assumption")
                .contains("legal entity ≠ brand")
                .contains("separate records, separate concerns");
    }

    @Test
    void should_declareALegalEntityMayOwnOneBrandOrMultipleBrands() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a mandatory multi-brand ownership rule subsection")
                .contains("#### Mandatory multi-brand ownership rule");

        assertThat(normalized)
                .as("Alignment doc must state a legal entity may own one brand or multiple brands")
                .contains("a legal entity may own one brand or multiple brands");

        assertThat(normalized)
                .as("Ownership cardinality must be legal entity 1 to 0..N brands")
                .contains("one-to-many from legal entity to brands")
                .contains("legal entity **1 → 0..n** brands")
                .contains("**active** ownership model");

        assertThat(normalized)
                .as("Ownership rule must reject forced exactly-one-brand-per-LE and auto-LE-per-brand")
                .contains("must not force a legal entity to own exactly one brand")
                .contains("must not invent a separate legal entity automatically for every brand");
    }

    @Test
    void should_documentWhatMultiBrandOwnershipMeansAndDoesNotMean() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must define multi-brand ownership meaning and non-meaning")
                .contains("#### What multi-brand ownership means")
                .contains("#### What multi-brand ownership does not mean");

        assertThat(normalized)
                .as("Multi-brand ownership must allow many, one, or zero brands per legal entity")
                .contains("referenced by **many** `brand` records")
                .contains("referenced by **exactly one** `brand`")
                .contains("**zero** linked brands")
                .contains("listing brands by `legalentityid`");

        assertThat(normalized)
                .as("Multi-brand ownership must not collapse LE/brand identity or force LE for every brand")
                .contains("does **not** mean brands are the same thing as legal entities")
                .contains("does **not** mean every brand must have a legal entity")
                .contains("does **not** mean multiple legal entities must be forced")
                .contains("does **not** authorize hard-coding which brands belong to which legal entity");

        assertThat(normalized)
                .as("Obsolete model must void single-brand-only legal entity ownership")
                .contains("a legal entity can own only one brand")
                .contains("a legal entity may own one brand or multiple brands");
    }

    @Test
    void should_declareABrandMayOptionallyLinkToOneLegalEntity() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a mandatory optional brand→legal-entity link subsection")
                .contains("#### Mandatory optional brand→legal-entity link");

        assertThat(normalized)
                .as("Alignment doc must state a brand may optionally link to one legal entity")
                .contains("a brand may optionally link to one legal entity");

        assertThat(normalized)
                .as("Optional link must be nullable brand→LE with at most one legal entity")
                .contains("brand→legal-entity association is **optional**")
                .contains("**at most one** legal entity")
                .contains("brand **0..1 →** legal entity")
                .contains("nullable fk / optional `legalentityid`")
                .contains("**active** optional link model");

        assertThat(normalized)
                .as("Optional link direction must be brand points to LE, not required brand_id as LE identity")
                .contains("brand optionally points to legal entity")
                .contains("not “legal entity requires a brand_id as identity");
    }

    @Test
    void should_documentWhatOptionalBrandLegalEntityLinkMeansAndDoesNotMean() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must define optional link meaning and non-meaning")
                .contains("#### What optional brand→legal-entity link means")
                .contains("#### What optional link does not mean");

        assertThat(normalized)
                .as("Optional link must allow nullable legalEntityId and zero-or-one LE per brand")
                .contains("`brand.legalentityid`")
                .contains("**nullable**")
                .contains("**zero or one** legal entity")
                .contains("without code changes")
                .contains("must not require a legal entity for brand create/read/menu");

        assertThat(normalized)
                .as("Optional link must not force LE for every brand or multi-LE on one brand row")
                .contains("does **not** mean every brand must have a legal entity")
                .contains("does **not** mean legal entity and brand are the same record")
                .contains("does **not** mean a brand may belong to multiple legal entities simultaneously")
                .contains("does **not** authorize required `brand_id` on `legalentity`");

        assertThat(normalized)
                .as("Obsolete model must void mandatory brand→LE for every brand")
                .contains("every brand must link to a legal entity")
                .contains("a brand may optionally link to one legal entity");
    }

    @Test
    void should_declareLegalEntityDataIsOptionalUnlessLegalTaxWorkflowsRequireIt() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a mandatory optional legal-entity data rule subsection")
                .contains("#### Mandatory optional legal-entity data rule");

        assertThat(normalized)
                .as("Alignment doc must state when legal entity data is optional vs required")
                .contains(
                        "legal entity data is optional unless accounting, vat, zatca, payroll, official documents, or legal/tax workflows require it");

        assertThat(normalized)
                .as("Optionality model must list default optional and required-when triggers")
                .contains("**optional** unless accounting, vat, zatca, payroll, official documents, or legal/tax workflows require it")
                .contains("do not collect or require le data for ordinary brand/menu/order ops")
                .contains("**active** optionality model");

        assertThat(normalized)
                .as("Source must reference SKB legal-entity and post-MVP compliance modules")
                .contains("skb v3 §1.3")
                .contains("§30.5")
                .contains("§30.6");
    }

    @Test
    void should_documentWhereLegalEntityDataIsOptionalRequiredAndNot() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must define optional vs required LE data boundaries")
                .contains("#### Where legal entity data stays optional")
                .contains("#### Where legal entity data is required")
                .contains("#### What this optionality means for implementation")
                .contains("#### What optional legal-entity data does not mean");

        assertThat(normalized)
                .as("Optional path must allow brand without legalEntityId for commercial ops")
                .contains("brand create/update, menu management")
                .contains("storing `brand` without `legalentityid` is valid")
                .contains("public brand/menu apis");

        assertThat(normalized)
                .as("Required path must cover accounting, VAT, ZATCA, payroll, official documents, legal/tax")
                .contains("**accounting**")
                .contains("**vat**")
                .contains("**zatca**")
                .contains("**payroll**")
                .contains("**official documents**")
                .contains("**legal/tax workflows**");

        assertThat(normalized)
                .as("Implementation must validate LE at workflow boundary, not as global brand invariant")
                .contains("do **not** make `legalentityid` mandatory on brand, order, or menu")
                .contains("validate presence of le data at the **workflow boundary**")
                .contains("does **not** mean zatca/vat/payroll may run without a resolved legal entity");

        assertThat(normalized)
                .as("Obsolete model must void always-required legal entity data")
                .contains("legal entity data is always required")
                .contains(
                        "legal entity data is optional unless accounting, vat, zatca, payroll, official documents, or legal/tax workflows require it");
    }

    @Test
    void should_declareCurrentBrandsAreOnlyTheFourSkbBrands() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a Brand portfolio section")
                .contains("## Brand portfolio (SKB-corrected)");

        assertThat(normalized)
                .as("Alignment doc must state that current brands are only the four SKB brands")
                .contains("the current brands are only")
                .contains("sh'hala")
                .contains("shabab")
                .contains("cheesypal")
                .contains("luqma");

        assertThat(normalized)
                .as("Alignment doc must declare exactly four current brands as a closed set")
                .contains("exactly four")
                .contains("four brands only")
                .contains("closed list");

        assertThat(normalized)
                .as("Alignment doc must state there is no fifth current brand")
                .contains("no fifth current brand");
    }

    @Test
    void should_documentNotCurrentBrandsAndSeedOnlyRules() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a Not current brands subsection")
                .contains("### Not current brands");

        assertThat(normalized)
                .as("Alignment doc must list LasTapas, Papel, and Tillit as not current")
                .contains("lastapas")
                .contains("papel")
                .contains("tillit")
                .contains("not** confirmed current brands")
                .contains("do **not** seed them as current")
                .contains("do **not** hard-code them");

        assertThat(normalized)
                .as("Alignment doc must require seed/data-only brand representation")
                .contains("seed / data only")
                .contains("never hard-coded");

        assertThat(normalized)
                .as("Alignment doc must allow later Brand records for non-current names only as data")
                .contains("normal `brand` records");
    }

    @Test
    void should_declareLasTapasPapelAndTillitMustNotBeSeededAsCurrentBrands() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a mandatory seed prohibition subsection")
                .contains("#### Mandatory seed prohibition");

        assertThat(normalized)
                .as("Alignment doc must state the mandatory seed prohibition for LasTapas, Papel, and Tillit")
                .contains("lastapas, papel, and tillit must not be seeded as current brands");

        assertThat(normalized)
                .as("Alignment doc must mark those three as prohibited as current seeds")
                .contains("prohibited as current seeds")
                .contains("must **not** be seeded as current brands")
                .contains("**prohibited** as confirmed current brand seeds");

        assertThat(normalized)
                .as("Seed prohibition must apply to Flyway and setup bootstrap paths")
                .contains("flyway seed")
                .contains("production setup scripts");
    }

    @Test
    void should_documentWhatMustNotBeSeededAsCurrentMeans() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must define what seed prohibition means operationally")
                .contains("#### What “must not be seeded as current” means")
                .contains("#### Later addition (data only)");

        assertThat(normalized)
                .as("Alignment doc must forbid seed migrations that establish obsolete brands as current")
                .contains("do **not** insert lastapas, papel, or tillit in seed migrations")
                .contains("initial/current brand portfolio")
                .contains("do **not** treat old docs that list six brands");

        assertThat(normalized)
                .as("Later addition section must remain present for non-current brand handling")
                .contains("later addition (data only)")
                .contains("normal brand records");
    }

    @Test
    void should_declareLasTapasPapelAndTillitMayOnlyBeAddedLaterAsNormalBrandRecords()
            throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a mandatory later-addition rule subsection")
                .contains("##### Mandatory later-addition rule");

        assertThat(normalized)
                .as("Alignment doc must state later addition only as normal Brand records")
                .contains(
                        "lastapas, papel, and tillit may only be added later as normal brand records");

        assertThat(normalized)
                .as("Alignment doc must mark allowed path as only normal Brand records added later")
                .contains("**only** as normal `brand` records")
                .contains("added later if the business chooses")
                .contains("**allowed later as data only**");

        assertThat(normalized)
                .as("Later addition must forbid seed/enum/hard-coded portfolio restoration")
                .contains("current-brand seed migrations")
                .contains("hard-coded enums")
                .contains("never as assumed current brands");
    }

    @Test
    void should_documentWhatNormalBrandRecordsAndLaterAdditionMean() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must define normal Brand records and what later addition does not mean")
                .contains("##### What “normal Brand records” means")
                .contains("##### What later addition does not mean");

        assertThat(normalized)
                .as("Normal Brand records must use the ordinary brand lifecycle without special-case types")
                .contains("same brand lifecycle as any other brand")
                .contains("no special-case java type")
                .contains("no flyway “current brands” seed that inserts them by default");

        assertThat(normalized)
                .as("Later addition must not restore six-brand defaults or authorize seeding/hard-coding")
                .contains("does **not** restore the obsolete six-brand model")
                .contains("does **not** authorize seeding them as current brands today")
                .contains("does **not** authorize hard-coding them")
                .contains("not** a reason to re-seed them as the default current set");
    }

    @Test
    void should_declareBrandsMustNeverBeHardCodedInEnumsControllersServicesRoutesOrPermissions()
            throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must include a Brand hard-coding prohibition section")
                .contains("### Brand hard-coding prohibition");

        assertThat(normalized)
                .as("Alignment doc must state the mandatory hard-coding prohibition")
                .contains(
                        "brands must never be hard-coded in java enums, controllers, services, routes, or permissions");

        assertThat(normalized)
                .as("Hard-coding ban must cover the five SKB locations and be marked prohibited")
                .contains("java enums")
                .contains("controllers")
                .contains("services")
                .contains("routes")
                .contains("permissions")
                .contains("**prohibited**")
                .contains("skb v3 §1.5");

        assertThat(normalized)
                .as("Hard-coding ban must apply to all brand names, not only obsolete ones")
                .contains("applies to **all** brand names")
                .contains("brand identity is **data**, not code");
    }

    @Test
    void should_documentWhereBrandHardCodingIsForbiddenAndWhatIsAllowedInstead() throws IOException {
        String content = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String normalized = normalizeBrandDocText(content);

        assertThat(content)
                .as("Alignment doc must list forbidden locations and allowed alternatives")
                .contains("#### Where hard-coding is forbidden")
                .contains("#### What is allowed instead")
                .contains("#### What hard-coding does not include");

        assertThat(normalized)
                .as("Forbidden locations table must name enums, controllers, services, routes, permissions")
                .contains("**java enums**")
                .contains("**controllers**")
                .contains("**services**")
                .contains("**routes**")
                .contains("**permissions**");

        assertThat(normalized)
                .as("Allowed path must be Brand data, scopes, and generic permissions—not brand enums")
                .contains("`brand` entities")
                .contains("seed the four current brands as **data** only")
                .contains("resolve brand access via **scopes**")
                .contains("generic permission codes");

        assertThat(normalized)
                .as("Classification enums (type/status) must remain allowed; brand-name enums must not")
                .contains("brand-type / status enums")
                .contains("those are not brand identities")
                .contains("generic enums for brand **type**");
    }

    /**
     * Normalizes curly apostrophes and case so brand-name assertions match UTF-8 docs.
     */
    private static String normalizeBrandDocText(String content) {
        return content
                .toLowerCase(Locale.ROOT)
                .replace('\u2019', '\'')
                .replace('\u2018', '\'');
    }

    @Test
    void should_referenceAlignmentDocFromReadmeOrObsoleteRegistry() throws IOException {
        String readme = Files.readString(README, StandardCharsets.UTF_8);
        String obsoleteRegistry = Files.readString(OBSOLETE_REGISTRY, StandardCharsets.UTF_8);
        String combined = (readme + "\n" + obsoleteRegistry).toLowerCase(Locale.ROOT);

        // Prefer explicit README pointer; allow registry cross-link as secondary discovery path.
        boolean readmePointsToAlignment = readme.contains("SKB_V3_ALIGNMENT.md");
        boolean registryMentionsAlignment = obsoleteRegistry.contains("SKB_V3_ALIGNMENT.md");

        assertThat(readmePointsToAlignment || registryMentionsAlignment)
                .as("README or obsolete registry must link to SKB_V3_ALIGNMENT.md for discoverability")
                .isTrue();

        assertThat(combined).contains("skb");
    }
}
