package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.order.dto.CreateOrderCommand;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderCustomerNoteTest {
    @Test
    void customerNoteIsOptionalAndBlankInputIsStoredAsNull() {
        assertThat(order(null).getCustomerNote()).isNull();
        assertThat(order("").getCustomerNote()).isNull();
        assertThat(order("   \t  ").getCustomerNote()).isNull();
    }

    @Test
    void preservesArabicEnglishAndMixedUserGeneratedTextExactly() {
        assertThat(order("  بدون بصل من فضلك  ").getCustomerNote())
                .isEqualTo("  بدون بصل من فضلك  ");
        assertThat(order("  No onions, please  ").getCustomerNote())
                .isEqualTo("  No onions, please  ");
        assertThat(order("  الطلب بدون صوص - call on arrival  ").getCustomerNote())
                .isEqualTo("  الطلب بدون صوص - call on arrival  ");
    }

    @Test
    void countsTheLimitByUnicodeCodePointsRatherThanUtf16Units() {
        String oneThousandEmoji = "🍔".repeat(1000);

        assertThat(order(oneThousandEmoji).getCustomerNote())
                .hasSize(oneThousandEmoji.length())
                .matches(note -> note.codePointCount(0, note.length()) == 1000);
        assertThatThrownBy(() -> order("🍔".repeat(1001)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("customerNote is invalid");
    }

    @Test
    void rejectsControlCharactersAndDangerousMarkup() {
        for (String note : new String[]{
                "اتصل\u0000عند الوصول",
                "<script>alert(1)</script>",
                "<img src=x onerror=alert(1)>",
                "javascript:alert(1)"}) {
            assertThatThrownBy(() -> order(note))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessage("customerNote is invalid");
        }
    }

    @Test
    void mapsCustomerNoteAsOptionalVarcharAndAcceptsItInTheCreateCommand() throws Exception {
        Column column = Order.class.getDeclaredField("customerNote").getAnnotation(Column.class);
        String migration = Files.readString(
                Path.of("src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(CreateOrderCommand.class.getRecordComponents())
                .anySatisfy(component -> {
                    assertThat(component.getName()).isEqualTo("customerNote");
                    assertThat(component.getType()).isEqualTo(String.class);
                });
        assertThat(column.name()).isEqualTo("customer_note");
        assertThat(column.nullable()).isTrue();
        assertThat(column.length()).isEqualTo(1000);
        assertThat(migration).contains("customer_note VARCHAR(1000)");
    }

    private static Order order(String customerNote) {
        return new Order(UUID.randomUUID(), null, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("100.0000"),
                BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("15.0000"),
                new BigDecimal("115.0000"), "SAR", customerNote);
    }
}
