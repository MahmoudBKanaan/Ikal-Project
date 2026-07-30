package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ProductVariantImplementationTest {

    private static final Path PRODUCT_ROOT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "product");
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration", "V72__create_product_variants.sql");

    @Test
    void productVariantImplementationMatchesSkbModuleAndSchema() throws Exception {
        assertThat(PRODUCT_ROOT.resolve("domain/ProductVariant.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("domain/ProductVariantStatus.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("repository/ProductVariantRepository.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("dto/ProductVariantResponse.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("mapper/ProductVariantMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE product_variants")
                .contains("product_id UUID NOT NULL REFERENCES products(id)")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .contains("sku VARCHAR(100) NOT NULL")
                .contains("CONSTRAINT uq_product_variants_sku UNIQUE (sku)")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("ix_product_variants_product_id")
                .contains("ix_product_variants_deleted_at");
    }
}
