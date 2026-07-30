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
class OrderItemArabicNameSnapshotTest {
    @Test
    void capturesAndTrimsTheArabicDisplayNameAtOrderTime() {
        OrderItem item = item("  برجر دجاج بالجبن - كبير  ");

        assertThat(item.getItemNameSnapshotAr()).isEqualTo("برجر دجاج بالجبن - كبير");
    }

    @Test
    void preservesArabicDiacriticsNumeralsAndMixedSkuTextExactly() {
        String name = "قَهْوَة عَرَبِيَّة ٢٥٠ مل - SKU A12";

        assertThat(item(name).getItemNameSnapshotAr()).isEqualTo(name);
    }

    @Test
    void retainsTheArabicSnapshotAcrossTheEntireItemLifecycle() {
        OrderItem item = item("بيتزا خضار");

        item.confirm();
        item.markPreparing();
        item.markReady();
        item.complete();

        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.COMPLETED);
        assertThat(item.getItemNameSnapshotAr()).isEqualTo("بيتزا خضار");
        assertThat(Arrays.stream(OrderItem.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setItemNameSnapshotAr", "changeItemNameSnapshotAr");
    }

    @Test
    void requiresANonBlankArabicSnapshot() {
        assertInvalidName(null, "itemNameSnapshotAr is required");
        assertInvalidName("", "itemNameSnapshotAr is required");
        assertInvalidName("   ", "itemNameSnapshotAr is required");
    }

    @Test
    void enforcesLengthByUnicodeCodePointsInsteadOfUtf8Bytes() {
        String exactly255ArabicCodePoints = "م".repeat(255);

        assertThat(item(exactly255ArabicCodePoints).getItemNameSnapshotAr())
                .matches(value -> value.codePointCount(0, value.length()) == 255);
        assertInvalidName(exactly255ArabicCodePoints + "ن", "itemNameSnapshotAr is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousMarkupInArabicSnapshot() {
        for (String name : new String[]{
                "برجر\u0000دجاج",
                "<script>alert(1)</script>",
                "<img src=x onerror=alert(1)>",
                "javascript:alert(1)"}) {
            assertInvalidName(name, "itemNameSnapshotAr is invalid");
        }
    }

    @Test
    void mapsArabicSnapshotAsRequiredImmutableVarcharAndDatabaseCheck() throws Exception {
        Column column = OrderItem.class.getDeclaredField("itemNameSnapshotAr")
                .getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V116__create_order_items.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("item_name_snapshot_ar");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(migration).contains("item_name_snapshot_ar VARCHAR(255) NOT NULL");
        assertThat(migration).contains(
                "ck_order_items_name_ar CHECK(btrim(item_name_snapshot_ar)<>'')");
    }

    private static void assertInvalidName(String name, String message) {
        assertThatThrownBy(() -> item(name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static OrderItem item(String arabicName) {
        return new OrderItem(UUID.randomUUID(), UUID.randomUUID(), null,
                "Chicken Burger", arabicName, 1, new BigDecimal("25.0000"));
    }
}
