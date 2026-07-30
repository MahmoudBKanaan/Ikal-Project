package com.ikal.ops.menu.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class MenuItemClarificationTest {

    @Test
    void recordsDuplicateWithoutMutatingEitherMenuItem() {
        MenuItem americano = item("Americano Coffee");
        MenuItem americanCoffee = item("American Coffee");
        MenuItemClarification clarification = new MenuItemClarification(
                americano.getId() == null ? UUID.randomUUID() : americano.getId(),
                americanCoffee.getId() == null ? UUID.randomUUID() : americanCoffee.getId(),
                null,
                null,
                MenuItemClarificationType.DUPLICATE,
                "Admin review found equivalent menu presentations");

        assertThat(clarification.getClarificationType())
                .isEqualTo(MenuItemClarificationType.DUPLICATE);
        assertThat(americano.getDisplayNameEn()).isEqualTo("Americano Coffee");
        assertThat(americanCoffee.getDisplayNameEn()).isEqualTo("American Coffee");
        assertThat(americano.getStatus()).isEqualTo(MenuItemStatus.ACTIVE);
        assertThat(americanCoffee.getStatus()).isEqualTo(MenuItemStatus.ACTIVE);
    }

    @Test
    void requiresTwoDistinctVariantsForSeparateSkuDecision() {
        UUID sourceItemId = UUID.randomUUID();
        UUID targetItemId = UUID.randomUUID();
        UUID sourceVariantId = UUID.randomUUID();
        UUID targetVariantId = UUID.randomUUID();

        MenuItemClarification clarification = new MenuItemClarification(
                sourceItemId,
                targetItemId,
                sourceVariantId,
                targetVariantId,
                MenuItemClarificationType.SEPARATE_SKU,
                "Recipes and SKU identity differ");

        assertThat(clarification.getSourceProductVariantId()).isEqualTo(sourceVariantId);
        assertThat(clarification.getTargetProductVariantId()).isEqualTo(targetVariantId);
        assertThatThrownBy(() -> new MenuItemClarification(
                        sourceItemId,
                        targetItemId,
                        null,
                        targetVariantId,
                        MenuItemClarificationType.SEPARATE_SKU,
                        "Separate"))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("sourceProductVariantId is required for SEPARATE_SKU");
        assertThatThrownBy(() -> new MenuItemClarification(
                        sourceItemId,
                        targetItemId,
                        sourceVariantId,
                        sourceVariantId,
                        MenuItemClarificationType.SEPARATE_SKU,
                        "Separate"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("separate SKU variants must differ");
    }

    @Test
    void rejectsSelfClarificationAndBlankReason() {
        UUID itemId = UUID.randomUUID();

        assertThatThrownBy(() -> new MenuItemClarification(
                        itemId, itemId, null, null, MenuItemClarificationType.ALIAS, "Alias"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("a menu item cannot clarify itself");
        assertThatThrownBy(() -> new MenuItemClarification(
                        itemId,
                        UUID.randomUUID(),
                        null,
                        null,
                        MenuItemClarificationType.ALIAS,
                        " "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
    }

    private static MenuItem item(String displayName) {
        return new MenuItem(
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                UUID.randomUUID(),
                null,
                displayName,
                displayName + " Arabic",
                displayName + " description",
                displayName + " Arabic description",
                null,
                5,
                null);
    }
}
