package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SeparateProductIdentityTest {
    private static final Path MIGRATIONS =
            Path.of("src", "main", "resources", "db", "migration");

    @Test
    void productSchemaAllowsDuplicateNamesAsSeparateUuidIdentities() throws Exception {
        String products = Files.readString(
                MIGRATIONS.resolve("V71__create_products.sql"), StandardCharsets.UTF_8);

        assertThat(products)
                .contains("id UUID PRIMARY KEY")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .doesNotContain("UNIQUE (name_en")
                .doesNotContain("UNIQUE (name_ar")
                .doesNotContain("name_en VARCHAR(255) NOT NULL UNIQUE")
                .doesNotContain("name_ar VARCHAR(255) NOT NULL UNIQUE");
    }

    @Test
    void skuIdentityIsExplicitlyOwnedByOneProduct() throws Exception {
        String variants = Files.readString(
                MIGRATIONS.resolve("V72__create_product_variants.sql"),
                StandardCharsets.UTF_8);

        assertThat(variants)
                .contains("product_id UUID NOT NULL REFERENCES products(id)")
                .contains("sku VARCHAR(100) NOT NULL")
                .contains("CONSTRAINT uq_product_variants_sku UNIQUE (sku)")
                .contains("ix_product_variants_product_id");
    }

}
