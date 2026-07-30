package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.CreateBrandRequest;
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
 * Guards SKB rule: Ensure a brand can exist without legal entity data.
 *
 * <p>SKB §1.3 / §18.3 — commercial brand identity does not require CR/VAT/LE linkage for ordinary
 * brand, menu, or order flows.
 */
@Tag("unit")
class BrandCanExistWithoutLegalEntityDataTest {

    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path BRAND_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "brand", "domain", "Brand.java");
    private static final Path SERVICE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "brand", "service", "DefaultBrandService.java");
    private static final Path CREATE_REQUEST = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "brand", "dto", "CreateBrandRequest.java");
    private static final Path PACKAGE_INFO =
            Path.of("src", "main", "java", "com", "ikal", "ops", "brand", "package-info.java");
    private static final Path BRAND_README = Path.of("docs", "modules", "brand", "README.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_ensureSchemaAllowsBrandWithoutLegalEntity() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v27)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("ADD COLUMN IF NOT EXISTS legal_entity_id UUID")
                .doesNotContain("legal_entity_id UUID NOT NULL");
    }

    @Test
    void should_documentBrandCanExistWithoutLegalEntityData() throws IOException {
        String domain = Files.readString(BRAND_DOMAIN, StandardCharsets.UTF_8);
        String service = Files.readString(SERVICE, StandardCharsets.UTF_8);
        String request = Files.readString(CREATE_REQUEST, StandardCharsets.UTF_8);
        String packageInfo = Files.readString(PACKAGE_INFO, StandardCharsets.UTF_8);
        String readme = Files.readString(BRAND_README, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("hasNoLegalEntityData")
                .contains("nullable = true")
                .doesNotContain("legalEntityId is required");

        assertThat(service)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("command.legalEntityId() != null");

        assertThat(request)
                .contains("Ensure a brand can exist without legal entity data")
                .doesNotContain("@NotNull UUID legalEntityId");

        assertThat(packageInfo).contains("Ensure a brand can exist without legal entity");
        assertThat(readme).contains("Ensure a brand can exist without legal entity data");
        assertThat(policy).contains("Ensure a brand can exist without legal entity data");
        assertThat(alignment).contains("Ensure a brand can exist without legal entity data");
    }

    @Test
    void domainAndApi_allowBrandWithoutLegalEntityData() throws Exception {
        Field field = Brand.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        Brand brand = new Brand(companyId, "SHabab", "شباب", "SHABAB", BrandType.RESTAURANT);
        assertThat(brand.getLegalEntityId()).isNull();
        assertThat(brand.hasNoLegalEntityData()).isTrue();
        assertThat(brand.isLinkedToLegalEntity()).isFalse();
        assertThat(brand.getStatus()).isEqualTo(BrandStatus.ACTIVE);
        assertThat(BrandResponse.from(brand).legalEntityId()).isNull();

        brand.deactivate("seasonal");
        brand.activate();
        brand.rename("SHabab Cloud", "شباب كلاود");
        assertThat(brand.hasNoLegalEntityData()).isTrue();

        brand.assignLegalEntity(UUID.randomUUID());
        assertThat(brand.hasNoLegalEntityData()).isFalse();
        brand.clearLegalEntity();
        assertThat(brand.hasNoLegalEntityData()).isTrue();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateBrandRequest(
                        companyId,
                        "SHabab",
                        "شباب",
                        "SHABAB",
                        BrandType.RESTAURANT,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();
    }
}
