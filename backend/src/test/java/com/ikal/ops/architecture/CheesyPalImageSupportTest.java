package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuItem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CheesyPalImageSupportTest {

    @Test
    void keepsImagesOnBrandSpecificMenuItemPresentations() {
        UUID companyId = UUID.randomUUID();
        UUID sharedProductId = UUID.randomUUID();
        MenuItem cheesyPalItem = item(
                companyId,
                UUID.randomUUID(),
                sharedProductId,
                "menu/cheesypal/classic-burger.webp");
        MenuItem luqmaItem = item(
                companyId,
                UUID.randomUUID(),
                sharedProductId,
                "menu/luqma/premium-burger.webp");

        assertThat(cheesyPalItem.getProductId()).isEqualTo(sharedProductId);
        assertThat(luqmaItem.getProductId()).isEqualTo(sharedProductId);
        assertThat(cheesyPalItem.getBrandId()).isNotEqualTo(luqmaItem.getBrandId());
        assertThat(cheesyPalItem.getImageFileId())
                .isEqualTo("menu/cheesypal/classic-burger.webp")
                .isNotEqualTo(luqmaItem.getImageFileId());
    }

    @Test
    void supportsReplacingAndRemovingAnImageReference() {
        MenuItem item = item(
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                "menu/cheesypal/burger.webp");

        item.updateDisplay(
                item.getDisplayNameEn(),
                item.getDisplayNameAr(),
                item.getDescriptionEn(),
                item.getDescriptionAr(),
                " menu/cheesypal/burger-v2.webp ");
        assertThat(item.getImageFileId()).isEqualTo("menu/cheesypal/burger-v2.webp");

        item.updateDisplay(
                item.getDisplayNameEn(),
                item.getDisplayNameAr(),
                item.getDescriptionEn(),
                item.getDescriptionAr(),
                " ");
        assertThat(item.getImageFileId()).isNull();
    }

    @Test
    void apiContractExposesOnlyTheFileReference() throws Exception {
        String responseSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "dto",
                "MenuItemResponse.java"));
        String entitySource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "MenuItem.java"));

        assertThat(responseSource).contains("String imageFileId");
        assertThat(responseSource).doesNotContain("byte[]").doesNotContain("imageContent");
        assertThat(entitySource).doesNotContain("CHEESYPAL").doesNotContain("CheesyPal");
    }

    private static MenuItem item(
            UUID companyId,
            UUID brandId,
            UUID productId,
            String imageFileId) {
        return new MenuItem(
                companyId,
                brandId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                productId,
                "Classic Cheeseburger",
                "\u062a\u0634\u064a\u0632 \u0628\u0631\u063a\u0631 \u0643\u0644\u0627\u0633\u064a\u0643",
                "Beef burger with melted cheese",
                "\u0628\u0631\u063a\u0631 \u0644\u062d\u0645 \u0645\u0639 \u062c\u0628\u0646 \u0630\u0627\u0626\u0628",
                imageFileId,
                12,
                null);
    }
}
