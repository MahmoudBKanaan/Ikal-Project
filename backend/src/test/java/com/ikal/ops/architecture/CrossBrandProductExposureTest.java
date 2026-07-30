package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CrossBrandProductExposureTest {
    private static final Path MENU_ITEM_MIGRATION =
            Path.of("src", "main", "resources", "db", "migration", "V75__create_menu_items.sql");

    @Test
    void domainAllowsSameProductIdentityWithDifferentBrandPresentations() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        MenuItem first = menuItem(companyId, UUID.randomUUID(), productId, "Classic", "Classic description");
        MenuItem second = menuItem(companyId, UUID.randomUUID(), productId, "Premium", "Premium description");

        assertThat(first.getProductId()).isEqualTo(productId);
        assertThat(second.getProductId()).isEqualTo(productId);
        assertThat(first.getBrandId()).isNotEqualTo(second.getBrandId());
        assertThat(first.getDisplayNameEn()).isNotEqualTo(second.getDisplayNameEn());
        assertThat(first.getDescriptionEn()).isNotEqualTo(second.getDescriptionEn());
    }

    @Test
    void schemaIndexesButDoesNotUniquelyConstrainProductId() throws Exception {
        String sql = Files.readString(MENU_ITEM_MIGRATION, StandardCharsets.UTF_8);

        assertThat(sql)
                .contains("product_id UUID REFERENCES products(id)")
                .contains("CREATE INDEX ix_menu_items_product_id ON menu_items (product_id)")
                .doesNotContain("UNIQUE (product_id)")
                .doesNotContain("product_id UUID UNIQUE");
    }

    private static MenuItem menuItem(
            UUID companyId,
            UUID brandId,
            UUID productId,
            String displayName,
            String description) {
        return new MenuItem(
                companyId,
                brandId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                productId,
                displayName,
                displayName + " Arabic",
                description,
                description + " Arabic",
                null,
                10,
                null);
    }
}
