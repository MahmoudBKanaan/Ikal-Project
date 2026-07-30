package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.menu.domain.MenuCategory;
import com.ikal.ops.menu.domain.MenuItem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LuqmaPremiumMenuSupportTest {

    @Test
    void representsPastriesSweetsAndDrinksAsBilingualMenuData() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID menuId = UUID.randomUUID();
        MenuCategory pastries = new MenuCategory(
                menuId, null, "Pastries", "\u0627\u0644\u0645\u0639\u062c\u0646\u0627\u062a", 1);
        MenuCategory sweets = new MenuCategory(
                menuId, null, "Sweets", "\u0627\u0644\u062d\u0644\u0648\u064a\u0627\u062a", 2);
        MenuCategory drinks = new MenuCategory(
                menuId, null, "Drinks", "\u0627\u0644\u0645\u0634\u0631\u0648\u0628\u0627\u062a", 3);
        List<MenuItem> items = List.of(
                item(companyId, brandId, menuId, "Premium Turkish Pastry",
                        "\u0641\u0637\u064a\u0631\u0629 \u062a\u0631\u0643\u064a\u0629 \u0641\u0627\u062e\u0631\u0629",
                        "menu/luqma/premium-pastry.webp"),
                item(companyId, brandId, menuId, "Signature Pistachio Sweet",
                        "\u062d\u0644\u0649 \u0627\u0644\u0641\u0633\u062a\u0642 \u0627\u0644\u0641\u0627\u062e\u0631",
                        "menu/luqma/pistachio-sweet.webp"),
                item(companyId, brandId, menuId, "Luqma Signature Tea",
                        "\u0634\u0627\u064a \u0644\u0642\u0645\u0629 \u0627\u0644\u0645\u0645\u064a\u0632",
                        "menu/luqma/signature-tea.webp"));

        assertThat(List.of(pastries.getNameEn(), sweets.getNameEn(), drinks.getNameEn()))
                .containsExactly("Pastries", "Sweets", "Drinks");
        assertThat(items)
                .extracting(MenuItem::getBrandId)
                .containsOnly(brandId);
        assertThat(items)
                .extracting(MenuItem::getImageFileId)
                .allMatch(path -> path.startsWith("menu/luqma/"));
        assertThat(items)
                .extracting(MenuItem::getDisplayNameAr)
                .allMatch(name -> !name.isBlank());
    }

    @Test
    void productionCatalogModelRemainsBrandNeutral() throws Exception {
        String categorySource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "MenuCategory.java"));
        String itemSource = Files.readString(Path.of(
                "src", "main", "java", "com", "ikal", "ops", "menu", "domain",
                "MenuItem.java"));

        assertThat(categorySource).doesNotContain("LUQMA").doesNotContain("Luqma");
        assertThat(itemSource).doesNotContain("LUQMA").doesNotContain("Luqma");
    }

    private static MenuItem item(
            UUID companyId, UUID brandId, UUID menuId,
            String nameEn, String nameAr, String imageFileId) {
        return new MenuItem(
                companyId, brandId, menuId, UUID.randomUUID(), null,
                nameEn, nameAr,
                "Premium Luqma presentation", "\u062a\u0642\u062f\u064a\u0645 \u0644\u0642\u0645\u0629 \u0627\u0644\u0641\u0627\u062e\u0631",
                imageFileId, 10, null);
    }
}
