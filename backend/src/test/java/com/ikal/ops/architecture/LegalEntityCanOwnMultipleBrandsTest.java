package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandSearchQuery;
import com.ikal.ops.brand.dto.BrandSearchRequest;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import jakarta.persistence.Column;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: Ensure one legal entity can own multiple brands.
 *
 * <p>SKB §1.3 / §18.3 — ownership cardinality is LE 1 → 0..N brands via non-unique {@code
 * brands.legal_entity_id}.
 */
@Tag("unit")
class LegalEntityCanOwnMultipleBrandsTest {

    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path BRAND_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "brand", "domain", "Brand.java");
    private static final Path BRAND_REPO = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "brand", "repository", "BrandRepository.java");
    private static final Path BRAND_SERVICE = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "brand", "service", "DefaultBrandService.java");
    private static final Path LEGAL_ENTITY_DOMAIN = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "legalentity", "domain", "LegalEntity.java");
    private static final Path BRAND_README = Path.of("docs", "modules", "brand", "README.md");
    private static final Path LEGAL_README = Path.of("docs", "modules", "legalentity", "README.md");
    private static final Path MIGRATION_POLICY = Path.of("docs", "database", "MIGRATION_POLICY.md");
    private static final Path SKB_ALIGNMENT = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");

    @Test
    void should_ensureSchemaAllowsMultipleBrandsPerLegalEntity() throws IOException {
        String v27 = Files.readString(V27, StandardCharsets.UTF_8);

        assertThat(v27)
                .contains("Ensure one legal entity can own multiple brands")
                .contains("do NOT add UNIQUE on legal_entity_id")
                .contains("fk_brands_legal_entity")
                .contains("ix_brands_legal_entity_id")
                .contains("ADD COLUMN IF NOT EXISTS legal_entity_id UUID");

        // No unique constraint on brands.legal_entity_id in V27.
        assertThat(v27)
                .doesNotContain("UNIQUE (legal_entity_id)")
                .doesNotContain("uq_brands_legal_entity");
    }

    @Test
    void should_documentOneLegalEntityCanOwnMultipleBrands() throws IOException {
        String brandDomain = Files.readString(BRAND_DOMAIN, StandardCharsets.UTF_8);
        String brandRepo = Files.readString(BRAND_REPO, StandardCharsets.UTF_8);
        String brandService = Files.readString(BRAND_SERVICE, StandardCharsets.UTF_8);
        String leDomain = Files.readString(LEGAL_ENTITY_DOMAIN, StandardCharsets.UTF_8);
        String brandReadme = Files.readString(BRAND_README, StandardCharsets.UTF_8);
        String leReadme = Files.readString(LEGAL_README, StandardCharsets.UTF_8);
        String policy = Files.readString(MIGRATION_POLICY, StandardCharsets.UTF_8);
        String alignment = Files.readString(SKB_ALIGNMENT, StandardCharsets.UTF_8);

        assertThat(brandDomain)
                .contains("Ensure one legal entity can own multiple brands")
                .contains("Ensure a brand can exist without legal entity data");
        assertThat(leDomain).contains("Ensure one legal entity can own multiple brands");
        assertThat(brandRepo)
                .contains("Ensure one legal entity can own multiple brands")
                .contains("findAccessibleByLegalEntityId")
                .contains("legalEntityId");
        assertThat(brandService)
                .contains("Ensure one legal entity can own multiple brands")
                .contains("No uniqueness check");
        assertThat(brandReadme).contains("Ensure one legal entity can own multiple brands");
        assertThat(leReadme).contains("Ensure one legal entity can own multiple brands");
        assertThat(policy).contains("Ensure one legal entity can own multiple brands");
        assertThat(alignment)
                .contains("Ensure one legal entity can own multiple brands")
                .contains("one brand or multiple brands");
    }

    @Test
    void domainAndApi_supportMultipleBrandsSharingOneLegalEntity() throws Exception {
        Field field = Brand.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.unique()).isFalse();
        assertThat(column.nullable()).isTrue();

        UUID companyId = UUID.randomUUID();
        UUID sharedLe = UUID.randomUUID();
        Brand a = new Brand(companyId, "SHabab", "شباب", "SHABAB", BrandType.RESTAURANT);
        Brand b = new Brand(companyId, "SH Hala", "شهالة", "SHHALA", BrandType.CLOUD);
        a.assignLegalEntity(sharedLe);
        b.assignLegalEntity(sharedLe);
        assertThat(a.getLegalEntityId()).isEqualTo(b.getLegalEntityId()).isEqualTo(sharedLe);

        LegalEntity le = new LegalEntity(companyId, "Shared LE", "كيان مشترك", "CR-MULTI-104");
        assertThat(le.hasNoBrandLink()).isTrue();

        Method listByLe = BrandRepository.class.getMethod("findAccessibleByLegalEntityId", UUID.class);
        assertThat(listByLe.getReturnType()).isEqualTo(java.util.List.class);

        boolean searchHasLegalEntityFilter = Arrays.stream(BrandRepository.class.getMethods())
                .filter(method -> method.getName().equals("searchAccessible"))
                .anyMatch(method -> Arrays.asList(method.getParameterTypes()).contains(UUID.class)
                        && method.getParameterCount() >= 6);
        assertThat(searchHasLegalEntityFilter).isTrue();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new BrandSearchRequest(
                        companyId, sharedLe, null, null, null, null)))
                .isEmpty();
        BrandSearchQuery query = new BrandSearchQuery(companyId, sharedLe, null, null, null, null);
        assertThat(query.legalEntityId()).isEqualTo(sharedLe);
    }
}
