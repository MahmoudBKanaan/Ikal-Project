package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ProductCategoryImplementationTest {

    private static final Path PRODUCT_ROOT =
            Path.of("src", "main", "java", "com", "ikal", "ops", "product");
    private static final Path MIGRATION = Path.of(
            "src", "main", "resources", "db", "migration", "V70__create_product_categories.sql");

    @Test
    void productCategoryImplementationMatchesSkbModuleAndSchema() throws Exception {
        assertThat(PRODUCT_ROOT.resolve("domain/ProductCategory.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("domain/ProductCategoryStatus.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("repository/ProductCategoryRepository.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("dto/ProductCategoryResponse.java")).exists();
        assertThat(PRODUCT_ROOT.resolve("mapper/ProductCategoryMapper.java")).exists();

        String sql = Files.readString(MIGRATION, StandardCharsets.UTF_8);
        assertThat(sql)
                .contains("CREATE TABLE product_categories")
                .contains("ikal_company_id UUID NOT NULL REFERENCES ikal_companies(id)")
                .contains("name_en VARCHAR(255) NOT NULL")
                .contains("name_ar VARCHAR(255) NOT NULL")
                .contains("status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE'")
                .contains("status IN ('ACTIVE', 'INACTIVE')")
                .contains("ix_product_categories_ikal_company_id")
                .contains("ix_product_categories_deleted_at");
    }
}
