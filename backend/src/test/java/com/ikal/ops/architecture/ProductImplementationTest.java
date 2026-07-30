package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ProductImplementationTest {

    private static final Path PRODUCT_ROOT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "product");
    private static final Path MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V71__create_products.sql");

    @Test
    void productImplementationMatchesSkbModuleAndSchema() throws Exception {
        assertThat(PRODUCT_ROOT.resolve("domain/Product.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("domain/ProductType.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("domain/ProductStatus.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("repository/ProductRepository.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("dto/ProductResponse.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("mapper/ProductMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE products")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("product_category_id UUID REFERENCES product_categories(id)")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .contains("product_type VARCHAR(50) NOT NULL")
                .contains("base_unit VARCHAR(50) NOT NULL")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("ix_products_product_category_id")
                .contains("ix_products_deleted_at");
    }
}
