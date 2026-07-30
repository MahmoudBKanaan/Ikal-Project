package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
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
 * Guards SKB rule: Add nullable {@code legal_entity_id} to {@code brands} (column + API surface).
 *
 * <p>See also {@link BrandCanLinkToLegalEntityWhenNeededTest} for the #103 capability rule
 * (<strong>Ensure {@code Brand} can link to a legal entity when needed</strong>).
 *
 * <p>SKB §1.3 / §18.3 — brand may optionally link to a legal entity; not required.
 */
@Tag("unit")
class BrandNullableLegalEntityIdTest {

    private static final Path BRAND_DOMAIN =
            Path.of("src", "main", "java", "com", "ikal", "ops", "brand", "domain", "Brand.java");
    private static final Path V27 =
            Path.of("src", "main", "resources", "db", "migration", "V27__align_schema_with_skb_v3.sql");
    private static final Path BRAND_README = Path.of("docs", "modules", "brand", "README.md");

    @Test
    void should_documentNullableLegalEntityIdOnBrands() throws IOException {
        String domain = Files.readString(BRAND_DOMAIN, StandardCharsets.UTF_8);
        String migration = Files.readString(V27, StandardCharsets.UTF_8);
        String readme = Files.readString(BRAND_README, StandardCharsets.UTF_8);

        assertThat(domain)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("legal_entity_id")
                .contains("legalEntityId")
                .contains("assignLegalEntity")
                .contains("clearLegalEntity");

        assertThat(migration)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("ADD COLUMN IF NOT EXISTS legal_entity_id UUID")
                .contains("ix_brands_legal_entity_id")
                .contains("fk_brands_legal_entity");

        assertThat(readme)
                .contains("Ensure a brand can exist without legal entity data")
                .contains("legal_entity_id");
    }

    @Test
    void domainAndApi_treatLegalEntityIdAsOptional() throws Exception {
        Field field = Brand.class.getDeclaredField("legalEntityId");
        Column column = field.getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();

        Brand brand = new Brand(UUID.randomUUID(), "Luqma", "لقمة", "LUQMA", BrandType.CLOUD);
        assertThat(brand.getLegalEntityId()).isNull();
        assertThat(BrandResponse.from(brand).legalEntityId()).isNull();

        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        assertThat(validator.validate(new CreateBrandRequest(
                        UUID.randomUUID(),
                        "Luqma",
                        "لقمة",
                        "LUQMA",
                        BrandType.CLOUD,
                        null,
                        null,
                        null,
                        null)))
                .isEmpty();
        assertThat(validator.validate(new CreateBrandRequest(
                        UUID.randomUUID(),
                        "Luqma",
                        "لقمة",
                        "LUQMA",
                        BrandType.CLOUD,
                        null,
                        null,
                        null,
                        UUID.randomUUID())))
                .isEmpty();
    }
}
