package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderItemModifierEnglishNameSnapshotTest {
    @Test
    void capturesAndTrimsTheEnglishModifierNameAtOrderTime() {
        OrderItemModifier snapshot = modifier("  Extra Cheddar Cheese  ");

        assertThat(snapshot.getModifierNameSnapshotEn()).isEqualTo("Extra Cheddar Cheese");
    }

    @Test
    void preservesEnglishPunctuationSizeAndSkuTextExactly() {
        String name = "Sauce (Large) - SKU MOD-A12";

        assertThat(modifier(name).getModifierNameSnapshotEn()).isEqualTo(name);
    }

    @Test
    void englishModifierSnapshotCannotBeMutated() {
        OrderItemModifier snapshot = modifier("Extra Cheese");

        snapshot.markUpdated(UUID.randomUUID());

        assertThat(snapshot.getModifierNameSnapshotEn()).isEqualTo("Extra Cheese");
        assertThat(Arrays.stream(OrderItemModifier.class.getMethods())
                .map(method -> method.getName()))
                .doesNotContain("setModifierNameSnapshotEn", "changeModifierNameSnapshotEn");
    }

    @Test
    void requiresANonBlankEnglishModifierSnapshot() {
        assertInvalidName(null, "modifierNameSnapshotEn is required");
        assertInvalidName("", "modifierNameSnapshotEn is required");
        assertInvalidName("   ", "modifierNameSnapshotEn is required");
    }

    @Test
    void enforcesLengthByUnicodeCodePoints() {
        String exactly255CodePoints = "M".repeat(254) + "🧀";

        assertThat(modifier(exactly255CodePoints).getModifierNameSnapshotEn())
                .matches(value -> value.codePointCount(0, value.length()) == 255);
        assertInvalidName(exactly255CodePoints + "X", "modifierNameSnapshotEn is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousMarkup() {
        for (String name : new String[]{
                "Extra\u0000Cheese",
                "<script>alert(1)</script>",
                "<img src=x onerror=alert(1)>",
                "javascript:alert(1)"}) {
            assertInvalidName(name, "modifierNameSnapshotEn is invalid");
        }
    }

    @Test
    void mapsEnglishModifierSnapshotAsRequiredImmutableVarchar() throws Exception {
        Column column = OrderItemModifier.class.getDeclaredField("modifierNameSnapshotEn")
                .getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V117__create_order_item_modifiers.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("modifier_name_snapshot_en");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(migration).contains("modifier_name_snapshot_en VARCHAR(255) NOT NULL");
        assertThat(migration).contains(
                "ck_order_item_modifiers_name_en CHECK(btrim(modifier_name_snapshot_en)<>'')");
    }

    private static void assertInvalidName(String name, String message) {
        assertThatThrownBy(() -> modifier(name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static OrderItemModifier modifier(String englishName) {
        return new OrderItemModifier(UUID.randomUUID(), UUID.randomUUID(), englishName,
                "جبنة إضافية", new BigDecimal("2.5000"));
    }
}
