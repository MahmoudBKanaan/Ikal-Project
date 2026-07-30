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
class OrderItemModifierArabicNameSnapshotTest {
    @Test
    void capturesAndTrimsTheArabicModifierNameAtOrderTime() {
        OrderItemModifier snapshot = modifier("  جبنة شيدر إضافية  ");

        assertThat(snapshot.getModifierNameSnapshotAr()).isEqualTo("جبنة شيدر إضافية");
    }

    @Test
    void preservesArabicDiacriticsNumeralsAndMixedSkuTextExactly() {
        String name = "صَلْصَة حَارَّة ٢× - SKU MOD-A12";

        assertThat(modifier(name).getModifierNameSnapshotAr()).isEqualTo(name);
    }

    @Test
    void arabicModifierSnapshotCannotBeMutated() {
        OrderItemModifier snapshot = modifier("جبنة إضافية");

        snapshot.markUpdated(UUID.randomUUID());

        assertThat(snapshot.getModifierNameSnapshotAr()).isEqualTo("جبنة إضافية");
        assertThat(Arrays.stream(OrderItemModifier.class.getMethods())
                .map(method -> method.getName()))
                .doesNotContain("setModifierNameSnapshotAr", "changeModifierNameSnapshotAr");
    }

    @Test
    void requiresANonBlankArabicModifierSnapshot() {
        assertInvalidName(null, "modifierNameSnapshotAr is required");
        assertInvalidName("", "modifierNameSnapshotAr is required");
        assertInvalidName("   ", "modifierNameSnapshotAr is required");
    }

    @Test
    void enforcesLengthByUnicodeCodePointsInsteadOfUtf8Bytes() {
        String exactly255ArabicCodePoints = "ص".repeat(255);

        assertThat(modifier(exactly255ArabicCodePoints).getModifierNameSnapshotAr())
                .matches(value -> value.codePointCount(0, value.length()) == 255);
        assertInvalidName(exactly255ArabicCodePoints + "س", "modifierNameSnapshotAr is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousMarkupInArabicSnapshot() {
        for (String name : new String[]{
                "جبنة\u0000إضافية",
                "<script>alert(1)</script>",
                "<img src=x onerror=alert(1)>",
                "javascript:alert(1)"}) {
            assertInvalidName(name, "modifierNameSnapshotAr is invalid");
        }
    }

    @Test
    void mapsArabicModifierSnapshotAsRequiredImmutableVarchar() throws Exception {
        Column column = OrderItemModifier.class.getDeclaredField("modifierNameSnapshotAr")
                .getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V117__create_order_item_modifiers.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("modifier_name_snapshot_ar");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(migration).contains("modifier_name_snapshot_ar VARCHAR(255) NOT NULL");
        assertThat(migration).contains(
                "ck_order_item_modifiers_name_ar CHECK(btrim(modifier_name_snapshot_ar)<>'')");
    }

    private static void assertInvalidName(String name, String message) {
        assertThatThrownBy(() -> modifier(name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static OrderItemModifier modifier(String arabicName) {
        return new OrderItemModifier(UUID.randomUUID(), UUID.randomUUID(), "Extra Cheese",
                arabicName, new BigDecimal("2.5000"));
    }
}
