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
class OrderItemEnglishNameSnapshotTest {
    @Test
    void capturesAndTrimsTheEnglishDisplayNameAtOrderTime() {
        OrderItem item = item("  Double Cheese Burger - Large  ");

        assertThat(item.getItemNameSnapshotEn())
                .isEqualTo("Double Cheese Burger - Large");
    }

    @Test
    void retainsTheEnglishSnapshotAcrossTheEntireItemLifecycle() {
        OrderItem item = item("Chicken Burger");

        item.confirm();
        item.markPreparing();
        item.markReady();
        item.complete();

        assertThat(item.getStatus()).isEqualTo(OrderItemStatus.COMPLETED);
        assertThat(item.getItemNameSnapshotEn()).isEqualTo("Chicken Burger");
        assertThat(Arrays.stream(OrderItem.class.getMethods()).map(method -> method.getName()))
                .doesNotContain("setItemNameSnapshotEn", "changeItemNameSnapshotEn");
    }

    @Test
    void requiresANonBlankEnglishSnapshot() {
        assertInvalidName(null, "itemNameSnapshotEn is required");
        assertInvalidName("", "itemNameSnapshotEn is required");
        assertInvalidName("   ", "itemNameSnapshotEn is required");
    }

    @Test
    void enforcesLengthByUnicodeCodePoints() {
        String exactly255CodePoints = "A".repeat(254) + "🍔";

        assertThat(item(exactly255CodePoints).getItemNameSnapshotEn())
                .matches(value -> value.codePointCount(0, value.length()) == 255);
        assertInvalidName(exactly255CodePoints + "B", "itemNameSnapshotEn is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousMarkup() {
        for (String name : new String[]{
                "Burger\u0000Large",
                "<script>alert(1)</script>",
                "<img src=x onerror=alert(1)>",
                "javascript:alert(1)"}) {
            assertInvalidName(name, "itemNameSnapshotEn is invalid");
        }
    }

    @Test
    void mapsEnglishSnapshotAsRequiredImmutableVarcharAndDatabaseCheck() throws Exception {
        Column column = OrderItem.class.getDeclaredField("itemNameSnapshotEn")
                .getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V116__create_order_items.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("item_name_snapshot_en");
        assertThat(column.nullable()).isFalse();
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(255);
        assertThat(migration).contains("item_name_snapshot_en VARCHAR(255) NOT NULL");
        assertThat(migration).contains(
                "ck_order_items_name_en CHECK(btrim(item_name_snapshot_en)<>'')");
    }

    private static void assertInvalidName(String name, String message) {
        assertThatThrownBy(() -> item(name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
    }

    private static OrderItem item(String englishName) {
        return new OrderItem(UUID.randomUUID(), UUID.randomUUID(), null, englishName,
                "برجر دجاج", 1, new BigDecimal("25.0000"));
    }
}
