package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.CreateBrandRequest;
import com.ikal.ops.brand.dto.UpdateBrandRequest;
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
 * Guards SKB rule: Ensure {@code Brand} can link to a legal entity when needed.
 *
 * <p>SKB §1.3 / §18.3 — preferred ownership direction is brand → optional legal entity (tax /
 * accounting when required). Link is never mandatory for ordinary brand flows.
 */
@Tag("unit")
class BrandCanLinkToLegalEntityWhenNeededTest {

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
    void should_ensureBrandCanLinkToLegalEntityInSchema() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v27)
                .contains("Ensure Brand can link to a legal entity when needed")
                .contains("ADD COLUMN IF NOT EXISTS legal_entity_id UUID")
                .contains("fk_brands_legal_entity")
                .contains("FOREIGN KEY (legal_entity_id) REFERENCES legal_entities")
                .contains("ix_brands_legal_entity_id");
    }

    @Test
    void should_documentBrandCanLinkToLegalEntityWhenNeeded() throws IOException {
        String domain = Files.readString(BRAND_DOMAIN, StandardCharsets.UTF_8);
        String service = Files.readString(SERVICE, StandardCharsets.UTF_8);
        String request = Files.readString(CREATE_REQUEST, StandardCharsets.UTF_8);
        String packageInfo = Files.readString(PACKAGE_INFO, StandardCharsets.UTF_8);
        String readme = Files.readString(BRAND_README, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("assignLegalEntity")
                .contains("clearLegalEntity")
                .contains("isLinkedToLegalEntity")
                .contains("nullable = true");

        assertThat(service)
                .contains("Ensure Brand can link to a legal entity when needed")
                .contains("assignLegalEntity")
                .contains("resolveLegalEntityForCompany");

        assertThat(request).contains("Ensure {@code Brand} can link to a legal entity when needed");
        assertThat(packageInfo).contains("Ensure {@code Brand} can link to a legal entity");
        assertThat(readme)
                .contains("Ensure `Brand` can link to a legal entity when needed")
                .contains("Ensure one legal entity can own multiple brands");
        assertThat(policy).contains("Ensure `Brand` can link to a legal entity when needed");
        assertThat(alignment).contains("Ensure `Brand` can link to a legal entity when needed");
    }

    @Test
    void domainAndApi_supportLinkingBrandToLegalEntityWhenNeeded() throws Exception {
        Field field = Brand.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        Brand brand = new Brand(companyId, "Luqma", "لقمة", "LUQMA", BrandType.CLOUD);
        assertThat(brand.isLinkedToLegalEntity()).isFalse();
        assertThat(BrandResponse.from(brand).legalEntityId()).isNull();

        UUID legalEntityId = UUID.randomUUID();
        brand.assignLegalEntity(legalEntityId);
        assertThat(brand.isLinkedToLegalEntity()).isTrue();
        assertThat(brand.belongsToLegalEntity(legalEntityId)).isTrue();
        assertThat(BrandResponse.from(brand).legalEntityId()).isEqualTo(legalEntityId);

        brand.clearLegalEntity();
        assertThat(brand.isLinkedToLegalEntity()).isFalse();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateBrandRequest(
                        companyId,
                        "Luqma",
                        "لقمة",
                        "LUQMA",
                        BrandType.CLOUD,
                        null,
                        null,
                        null,
                        legalEntityId)))
                .isEmpty();
        assertThat(validator.validate(new CreateBrandRequest(
                        companyId,
                        "Luqma",
                        "لقمة",
                        "LUQMA",
                        BrandType.CLOUD,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();
        assertThat(validator.validate(new UpdateBrandRequest(
                        "Luqma",
                        "لقمة",
                        BrandType.CLOUD,
                        null,
                        null,
                        null,
                        null,
                        null,
                        legalEntityId,
                        false)))
                .isEmpty();
    }
}
