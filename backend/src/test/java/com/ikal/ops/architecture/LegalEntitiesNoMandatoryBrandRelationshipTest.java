package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.dto.CreateLegalEntityRequest;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import jakarta.persistence.Column;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Ensure {@code legal_entities} has no mandatory brand relationship.
 *
 * <p>SKB §1.3 / §18.2 — Legal entity is not brand identity; V1 required {@code brand_id}; V27
 * relaxes it. Preferred ownership is {@code brands.legal_entity_id}.
 */
@Tag("unit")
class LegalEntitiesNoMandatoryBrandRelationshipTest {

    private static final Path V1 =
            Path.of("src", "main", "resources", "db", "migration", "V1__create_foundation_tables.sql");
    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path DOMAIN = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "legalentity", "domain", "LegalEntity.java");
    private static final Path CREATE_REQUEST = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "legalentity", "dto", "CreateLegalEntityRequest.java");
    private static final Path SERVICE = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "legalentity",
            "service",
            "DefaultLegalEntityService.java");
    private static final Path PACKAGE_INFO =
            Path.of("src", "main", "java", "com", "ikal", "ops", "legalentity", "package-info.java");
    private static final Path MODULE_README = Path.of("docs", "modules", "legalentity", "README.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_ensureLegalEntitiesHasNoMandatoryBrandRelationshipInSchema() throws IOException {
        String v1 = Files.readString(V1, StandardCharsets.UTF_8);
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        // Historical expand baseline: brand_id was required on legal_entities.
        assertThat(v1)
                .contains("CREATE TABLE legal_entities")
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)");

        // Ensure legal_entities has no mandatory brand relationship (relax).
        assertThat(v27)
                .contains("Ensure legal_entities has no mandatory brand relationship")
                .contains("ALTER TABLE legal_entities")
                .contains("ALTER COLUMN brand_id DROP NOT NULL");

        int leAlter = v27.indexOf("ALTER TABLE legal_entities");
        assertThat(leAlter).isGreaterThanOrEqualTo(0);
        String leSection = v27.substring(leAlter, Math.min(leAlter + 350, v27.length()));
        assertThat(leSection).contains("ALTER COLUMN brand_id DROP NOT NULL");
    }

    @Test
    void should_documentNoMandatoryBrandRelationship() throws IOException {
        String domain = Files.readString(DOMAIN, StandardCharsets.UTF_8);
        String request = Files.readString(CREATE_REQUEST, StandardCharsets.UTF_8);
        String service = Files.readString(SERVICE, StandardCharsets.UTF_8);
        String packageInfo = Files.readString(PACKAGE_INFO, StandardCharsets.UTF_8);
        String readme = Files.readString(MODULE_README, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure {@code legal_entities} has no mandatory brand relationship")
                .contains("Ensure one legal entity can own multiple brands")
                .contains("nullable = true")
                .contains("hasNoBrandLink")
                .doesNotContain("brandId is required");

        assertThat(request)
                .contains("Ensure {@code legal_entities} has no mandatory brand relationship")
                .contains("UUID brandId")
                .doesNotContain("@NotNull UUID brandId");

        assertThat(service)
                .contains("Ensure legal_entities has no mandatory brand relationship")
                .doesNotContain("command.brandId(), \"brandId is required\"");

        assertThat(packageInfo).contains("Ensure {@code legal_entities} has no mandatory brand");
        assertThat(readme).contains("Ensure `legal_entities` has no mandatory brand relationship");
        assertThat(policy).contains("Ensure `legal_entities` has no mandatory brand relationship");
        assertThat(alignment).contains("Ensure `legal_entities` has no mandatory brand relationship");
    }

    @Test
    void domainAndApi_allowLegalEntityWithNullBrandId() throws Exception {
        Field brandIdField = LegalEntity.class.getDeclaredField("brandId");
        Column column = brandIdField.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("brand_id");
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        LegalEntity standalone =
                new LegalEntity(companyId, "Standalone LE", "كيان مستقل", "CR-STANDALONE-102");
        assertThat(standalone.getBrandId()).isNull();
        assertThat(standalone.hasNoBrandLink()).isTrue();
        assertThat(LegalEntityResponse.from(standalone).brandId()).isNull();

        LegalEntity withOptionalBrand = new LegalEntity(
                companyId,
                UUID.randomUUID(),
                "Linked LE",
                "كيان مرتبط",
                "CR-LINKED-102");
        assertThat(withOptionalBrand.getBrandId()).isNotNull();
        assertThat(withOptionalBrand.hasNoBrandLink()).isFalse();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateLegalEntityRequest(
                        companyId,
                        null,
                        "Standalone LE",
                        "كيان مستقل",
                        "CR-STANDALONE-102",
                        null,
                        null,
                        null,
                        "SA")))
                .isEmpty();
        assertThat(validator.validate(new CreateLegalEntityRequest(
                        companyId,
                        UUID.randomUUID(),
                        "Linked LE",
                        "كيان مرتبط",
                        "CR-LINKED-102",
                        null,
                        null,
                        null,
                        "SA")))
                .isEmpty();
    }
}
