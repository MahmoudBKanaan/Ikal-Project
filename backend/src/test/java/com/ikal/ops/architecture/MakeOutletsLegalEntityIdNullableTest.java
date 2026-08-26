package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.dto.CreateOutletRequest;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.UpdateOutletRequest;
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
 * Guards SKB rule: Make {@code outlets.legal_entity_id} nullable.
 *
 * <p>SKB §18.4 — V23 created the column as NOT NULL; V27 relaxes it so outlets can exist without a
 * legal entity. Brand remains required.
 */
@Tag("unit")
class MakeOutletsLegalEntityIdNullableTest {

    private static final Path V23 = Path.of(
            "src",
            "main",
            "resources",
            "db",
            "migration",
            "V23__create_outlets_kitchens_and_brand_kitchens.sql");
    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path OUTLET_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "outlet", "domain", "Outlet.java");
    private static final Path SERVICE = Path.of(
            "src",
            "main",
            "java",
            "com",
            "ikal",
            "ops",
            "outlet",
            "service",
            "DefaultOutletService.java");
    private static final Path OUTLET_README = Path.of("docs", "modules", "outlet", "README.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_makeOutletsLegalEntityIdNullableInSchema() throws IOException {
        String v23 = Files.readString(V23, StandardCharsets.UTF_8);
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        // Historical: column existed as NOT NULL (expand baseline).
        assertThat(v23)
                .contains("CREATE TABLE outlets")
                .contains("legal_entity_id UUID NOT NULL REFERENCES legal_entities(id)");

        // Make outlets.legal_entity_id nullable (relax phase); brand_id stays required.
        assertThat(v27)
                .contains("Make outlets.legal_entity_id nullable")
                .contains("brand_id remains required")
                .contains("ALTER TABLE outlets")
                .contains("ALTER COLUMN legal_entity_id DROP NOT NULL")
                .contains("Add indexes for outlets.legal_entity_id")
                .contains("ix_outlets_legal_entity_id");

        int outletsAlter = v27.indexOf("ALTER TABLE outlets");
        assertThat(outletsAlter).isGreaterThanOrEqualTo(0);
        String outletsSection = v27.substring(outletsAlter, Math.min(outletsAlter + 400, v27.length()));
        assertThat(outletsSection)
                .contains("ALTER COLUMN legal_entity_id DROP NOT NULL")
                .doesNotContain("ALTER COLUMN brand_id");
    }

    @Test
    void should_documentMakeOutletsLegalEntityIdNullable() throws IOException {
        String domain = Files.readString(OUTLET_DOMAIN, StandardCharsets.UTF_8);
        String service = Files.readString(SERVICE, StandardCharsets.UTF_8);
        String readme = Files.readString(OUTLET_README, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("nullable = true")
                .contains("unlinkLegalEntity");

        assertThat(service)
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("unlinkLegalEntity")
                .contains("clearLegalEntity");

        assertThat(readme)
                .contains("Make `outlets.legal_entity_id` nullable")
                .contains("Ensure an outlet can exist without legal entity data");
        assertThat(policy)
                .contains("Make `outlets.legal_entity_id` nullable")
                .contains("Ensure an outlet can exist without legal entity data");
        assertThat(alignment).contains("Ensure an outlet can exist without legal entity data");
    }

    @Test
    void domainAndApi_allowNullLegalEntityIdOnOutlet() throws Exception {
        Field field = Outlet.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Outlet outlet = new Outlet(companyId, brandId, "Branch", "فرع", OutletType.PHYSICAL_BRANCH);
        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(OutletResponse.from(outlet).legalEntityId()).isNull();

        UUID legalEntityId = UUID.randomUUID();
        outlet.linkLegalEntity(legalEntityId);
        assertThat(outlet.getLegalEntityId()).isEqualTo(legalEntityId);
        outlet.unlinkLegalEntity();
        assertThat(outlet.getLegalEntityId()).isNull();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateOutletRequest(
                        companyId,
                        brandId,
                        null,
                        "Branch",
                        "فرع",
                        OutletType.PHYSICAL_BRANCH,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();

        assertThat(validator.validate(new UpdateOutletRequest(
                        "Branch",
                        "فرع",
                        OutletType.PHYSICAL_BRANCH,
                        null,
                        true,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();
    }
}
