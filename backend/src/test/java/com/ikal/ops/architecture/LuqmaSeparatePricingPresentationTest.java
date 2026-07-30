package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import com.ikal.ops.menu.domain.MenuItemPrice;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LuqmaSeparatePricingPresentationTest {

    @Test
    void sharedProductDoesNotShareBrandPresentationOrPrice() {
        UUID companyId = UUID.randomUUID();
        UUID productId = UUID.randomUUID();
        MenuItem cheesyPal = item(
                companyId, UUID.randomUUID(), productId,
                "Classic Cheeseburger", "menu/cheesypal/classic.webp");
        MenuItem luqma = item(
                companyId, UUID.randomUUID(), productId,
                "Luqma Signature Burger", "menu/luqma/signature.webp");
        UUID cheesyPalMenuItemId = UUID.randomUUID();
        UUID luqmaMenuItemId = UUID.randomUUID();
        MenuItemPrice cheesyPalPrice = price(cheesyPalMenuItemId, "24.0000");
        MenuItemPrice luqmaPrice = price(luqmaMenuItemId, "39.0000");

        assertThat(cheesyPal.getProductId()).isEqualTo(productId);
        assertThat(luqma.getProductId()).isEqualTo(productId);
        assertThat(cheesyPal.getBrandId()).isNotEqualTo(luqma.getBrandId());
        assertThat(cheesyPal.getDisplayNameEn()).isNotEqualTo(luqma.getDisplayNameEn());
        assertThat(cheesyPal.getImageFileId()).isNotEqualTo(luqma.getImageFileId());
        assertThat(cheesyPalPrice.getMenuItemId()).isEqualTo(cheesyPalMenuItemId);
        assertThat(luqmaPrice.getMenuItemId()).isEqualTo(luqmaMenuItemId);
        assertThat(cheesyPalPrice.getPrice()).isNotEqualByComparingTo(luqmaPrice.getPrice());
    }

    @Test
    void schemaOwnsPresentationByMenuItemAndPriceByMenuItem() throws Exception {
        String itemSql = Files.readString(Path.of(
                "src", "main", "resources", "db", "migration",
                "V75__create_menu_items.sql"), StandardCharsets.UTF_8);
        String priceSql = Files.readString(Path.of(
                "src", "main", "resources", "db", "migration",
                "V76__create_menu_item_prices.sql"), StandardCharsets.UTF_8);

        assertThat(itemSql)
                .contains("brand_id UUID NOT NULL REFERENCES brands(id)")
                .contains("product_id UUID REFERENCES products(id)")
                .contains("display_name_en VARCHAR(255) NOT NULL")
                .contains("image_file_id VARCHAR(255)")
                .doesNotContain("UNIQUE (product_id)");
        assertThat(priceSql)
                .contains("menu_item_id UUID NOT NULL REFERENCES menu_items(id)")
                .doesNotContain("product_id");
    }

    private static MenuItem item(
            UUID companyId, UUID brandId, UUID productId, String name, String imageFileId) {
        return new MenuItem(
                companyId, brandId, UUID.randomUUID(), UUID.randomUUID(), productId,
                name, name + " Arabic", "Brand presentation", "Brand presentation Arabic",
                imageFileId, 12, null);
    }

    private static MenuItemPrice price(UUID menuItemId, String amount) {
        return new MenuItemPrice(
                menuItemId,
                null, null, new BigDecimal(amount), "SAR", true,
                LocalDate.of(2026, 7, 13), null);
    }
}
