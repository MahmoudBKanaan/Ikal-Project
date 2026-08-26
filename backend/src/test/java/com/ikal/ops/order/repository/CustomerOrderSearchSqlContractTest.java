package com.ikal.ops.order.repository;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class CustomerOrderSearchSqlContractTest {
    @Test
    void searchUsesParameterizedSelfScopedFiltersAndStablePagination() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/ikal/ops/order/repository/"
                        + "JdbcCustomerOrderReadRepository.java"), StandardCharsets.UTF_8);

        assertThat(source).contains(
                "ikal_company_id = ? AND customer_id = ? AND deleted_at IS NULL");
        assertThat(source).contains("brand_id = ?");
        assertThat(source).contains("status = ?");
        assertThat(source).contains("order_type = ?");
        assertThat(source).contains("placed_at >= ?", "placed_at <= ?");
        assertThat(source).contains(
                "ORDER BY orders.placed_at DESC NULLS LAST, orders.created_at DESC, orders.id DESC");
        assertThat(source).contains("where + \"\\nORDER BY");
        assertThat(source).contains("LIMIT ? OFFSET ?");
        assertThat(source).contains(
                "WHERE order_items.order_id = orders.id",
                "ORDER BY order_items.created_at, order_items.id",
                "LIMIT 1",
                "first_item.menu_item_id AS first_item_menu_item_id",
                "first_item.image_file_id AS first_item_image_file_id");
        assertThat(source).doesNotContain("guest_full_name", "guest_phone", "guest_email");
    }
}
