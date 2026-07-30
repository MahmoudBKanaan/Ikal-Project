package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.dto.CreateLegalEntityRequest;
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
 * Guards SKB rule: Remove the design assumption that {@code legal_entities.brand_id} is mandatory.
 *
 * <p>See also {@link LegalEntitiesNoMandatoryBrandRelationshipTest} for the stronger #102 phrasing
 * (<strong>Ensure {@code legal_entities} has no mandatory brand relationship</strong>).
 *
 * <p>SKB §1.3 / §18.2 — Legal entity is not brand identity; brand link is optional.
 */
@Tag("unit")
class LegalEntityBrandIdNotMandatoryTest {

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
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path MODULE_README = Path.of("docs", "modules", "legalentity", "README.md");

    @Test
    void should_documentRemovalOfMandatoryBrandIdAssumption() throws IOException {
        String domain = Files.readString(DOMAIN, StandardCharsets.UTF_8);
        String request = Files.readString(CREATE_REQUEST, StandardCharsets.UTF_8);
        String service = Files.readString(SERVICE, StandardCharsets.UTF_8);
        String migration = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        String readme = Files.readString(MODULE_README, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure {@code legal_entities} has no mandatory brand relationship")
                .contains("hasNoBrandLink")
                .doesNotContain("brandId is required");

        assertThat(request)
                .contains("Ensure {@code legal_entities} has no mandatory brand relationship")
                .contains("UUID brandId")
                .doesNotContain("@NotNull UUID brandId");

        assertThat(service)
                .contains("Ensure legal_entities has no mandatory brand relationship")
                .doesNotContain("command.brandId(), \"brandId is required\"");

        assertThat(migration)
                .contains("Ensure legal_entities has no mandatory brand relationship")
                .contains("ALTER COLUMN brand_id DROP NOT NULL");

        assertThat(readme)
                .contains("Ensure `legal_entities` has no mandatory brand relationship")
                .contains("No mandatory brand");
    }

    @Test
    void domainAndValidation_allowLegalEntityWithoutBrandId() throws Exception {
        Field brandIdField = LegalEntity.class.getDeclaredField("brandId");
        Column column = brandIdField.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.nullable()).isTrue();

        LegalEntity entity = new LegalEntity(
                UUID.randomUUID(), "Standalone LE", "كيان مستقل", "CR-STANDALONE");
        assertThat(entity.getBrandId()).isNull();
        assertThat(entity.hasNoBrandLink()).isTrue();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateLegalEntityRequest(
                        UUID.randomUUID(),
                        null,
                        "Standalone LE",
                        "كيان مستقل",
                        "CR-STANDALONE",
                        null,
                        null,
                        null,
                        "SA")))
                .isEmpty();
    }
}
