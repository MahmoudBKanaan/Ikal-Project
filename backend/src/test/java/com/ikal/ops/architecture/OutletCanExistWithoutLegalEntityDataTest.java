package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.dto.CreateOutletRequest;
import com.ikal.ops.outlet.dto.OutletResponse;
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
 * Guards SKB rule: Ensure an outlet can exist without legal entity data.
 *
 * <p>SKB §18.4 — physical branch / operating location does not require LE linkage for ordinary
 * location ops; {@code brandId} remains required.
 */
@Tag("unit")
class OutletCanExistWithoutLegalEntityDataTest {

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
    private static final Path CREATE_REQUEST = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "outlet", "dto", "CreateOutletRequest.java");
    private static final Path PACKAGE_INFO =
            Path.of("src", "main", "java", "com", "ikal", "ops", "outlet", "package-info.java");
    private static final Path OUTLET_README = Path.of("docs", "modules", "outlet", "README.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_ensureSchemaAllowsOutletWithoutLegalEntity() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v27)
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("ALTER TABLE outlets")
                .contains("ALTER COLUMN legal_entity_id DROP NOT NULL");
    }

    @Test
    void should_documentOutletCanExistWithoutLegalEntityData() throws IOException {
        String domain = Files.readString(OUTLET_DOMAIN, StandardCharsets.UTF_8);
        String service = Files.readString(SERVICE, StandardCharsets.UTF_8);
        String request = Files.readString(CREATE_REQUEST, StandardCharsets.UTF_8);
        String packageInfo = Files.readString(PACKAGE_INFO, StandardCharsets.UTF_8);
        String readme = Files.readString(OUTLET_README, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("hasNoLegalEntityData")
                .contains("nullable = true")
                .doesNotContain("legalEntityId is required");

        assertThat(service)
                .contains("Ensure an outlet can exist without legal entity data")
                .contains("command.legalEntityId() != null");

        assertThat(request)
                .contains("Ensure an outlet can exist without legal entity data")
                .doesNotContain("@NotNull UUID legalEntityId");

        assertThat(packageInfo).contains("Ensure an outlet can exist without legal entity");
        assertThat(readme).contains("Ensure an outlet can exist without legal entity data");
        assertThat(policy).contains("Ensure an outlet can exist without legal entity data");
        assertThat(alignment).contains("Ensure an outlet can exist without legal entity data");
    }

    @Test
    void domainAndApi_allowOutletWithoutLegalEntityData() throws Exception {
        Field field = Outlet.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Outlet outlet = new Outlet(companyId, brandId, "Abha Branch", "فرع أبها", OutletType.PHYSICAL_BRANCH);
        assertThat(outlet.getLegalEntityId()).isNull();
        assertThat(outlet.hasNoLegalEntityData()).isTrue();
        assertThat(outlet.getBrandId()).isEqualTo(brandId);
        assertThat(outlet.getStatus()).isEqualTo(OutletStatus.ACTIVE);
        assertThat(OutletResponse.from(outlet).legalEntityId()).isNull();

        outlet.deactivate("maintenance");
        outlet.activate();
        outlet.rename("Abha Drive", "أبها درايف");
        outlet.updateLocation("Abha", "Street 1", "شارع 1", null, null);
        assertThat(outlet.hasNoLegalEntityData()).isTrue();

        outlet.linkLegalEntity(UUID.randomUUID());
        assertThat(outlet.hasNoLegalEntityData()).isFalse();
        outlet.unlinkLegalEntity();
        assertThat(outlet.hasNoLegalEntityData()).isTrue();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateOutletRequest(
                        companyId,
                        brandId,
                        null,
                        "Abha Branch",
                        "فرع أبها",
                        OutletType.PHYSICAL_BRANCH,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();
    }
}
