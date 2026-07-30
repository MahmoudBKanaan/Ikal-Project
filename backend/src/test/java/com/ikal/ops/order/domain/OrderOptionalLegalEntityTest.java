package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class OrderOptionalLegalEntityTest {
    @Test
    void orderCanExistWithoutLegalEntityOwnership() {
        Order order = order(null);

        assertThat(order.getLegalEntityId()).isNull();
        assertThat(order.getBrandId()).isNotNull();
        assertThat(order.belongsToIkalCompany(order.getIkalCompanyId())).isTrue();
    }

    @Test
    void orderCanOptionallyReferenceOneLegalEntity() {
        UUID legalEntityId = UUID.randomUUID();

        assertThat(order(legalEntityId).getLegalEntityId()).isEqualTo(legalEntityId);
    }

    @Test
    void jpaAndDatabaseMappingsKeepLegalEntityNullable() throws Exception {
        Column column = Order.class.getDeclaredField("legalEntityId").getAnnotation(Column.class);
        String migration = Files.readString(Path.of(
                "src/main/resources/db/migration/V115__create_orders.sql"),
                StandardCharsets.UTF_8);

        assertThat(column.name()).isEqualTo("legal_entity_id");
        assertThat(column.nullable()).isTrue();
        assertThat(migration)
                .contains("legal_entity_id UUID REFERENCES legal_entities(id)")
                .doesNotContain("legal_entity_id UUID NOT NULL");
    }

    private static Order order(UUID legalEntityId) {
        return new Order(UUID.randomUUID(), legalEntityId, UUID.randomUUID(), null, null, null,
                UUID.randomUUID(), OrderType.PICKUP, new BigDecimal("10.00"), BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1.50"), new BigDecimal("11.50"), "SAR", null);
    }
}
