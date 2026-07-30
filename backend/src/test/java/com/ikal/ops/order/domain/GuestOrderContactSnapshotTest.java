package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class GuestOrderContactSnapshotTest {
    @Test
    void attachesValidatedGuestSnapshotOnlyToAccountlessOrder() {
        Order guestOrder = order(null);
        guestOrder.attachGuestCustomerData(new GuestOrderCustomerData(
                "  زائر  ", " +966500000004 ", "VISITOR@EXAMPLE.COM"));

        assertThat(guestOrder.getCustomerId()).isNull();
        assertThat(guestOrder.getGuestFullName()).isEqualTo("زائر");
        assertThat(guestOrder.getGuestPhone()).isEqualTo("+966500000004");
        assertThat(guestOrder.getGuestEmail()).isEqualTo("visitor@example.com");

        assertThatThrownBy(() -> order(UUID.randomUUID()).attachGuestCustomerData(
                new GuestOrderCustomerData("Guest", "+966500000005", null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("account order cannot contain guest customer data");
        assertThatThrownBy(() -> guestOrder.attachGuestCustomerData(
                new GuestOrderCustomerData("Other", "+966500000006", null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("guest customer data is already attached");
    }

    @Test
    void mapsMinimizedImmutableSnapshotAndDatabaseExclusivityChecks() throws Exception {
        assertColumn("guestFullName", "guest_full_name", 255);
        assertColumn("guestPhone", "guest_phone", 50);
        assertColumn("guestEmail", "guest_email", 255);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V119__add_guest_order_contact_snapshot.sql"),
                StandardCharsets.UTF_8);

        assertThat(migration).contains("ck_orders_account_guest_contact_exclusive");
        assertThat(migration).contains("ck_orders_guest_contact_pair");
        assertThat(migration).contains("customer_id IS NULL");
    }

    private static void assertColumn(String fieldName, String columnName, int length)
            throws Exception {
        Column column = Order.class.getDeclaredField(fieldName).getAnnotation(Column.class);
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.updatable()).isFalse();
        assertThat(column.length()).isEqualTo(length);
    }

    private static Order order(UUID customerId) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, customerId,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                new BigDecimal("10.0000"), "SAR", null);
    }
}
