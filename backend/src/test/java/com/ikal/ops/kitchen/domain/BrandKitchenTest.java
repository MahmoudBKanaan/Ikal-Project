package com.ikal.ops.kitchen.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class BrandKitchenTest {

    @Test
    void createsActiveBrandKitchenLink() {
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();

        BrandKitchen link = new BrandKitchen(brandId, kitchenId);

        assertThat(link.getBrandId()).isEqualTo(brandId);
        assertThat(link.getKitchenId()).isEqualTo(kitchenId);
        assertThat(link.linksBrand(brandId)).isTrue();
        assertThat(link.linksKitchen(kitchenId)).isTrue();
        assertThat(link.getStatus()).isEqualTo(BrandKitchenStatus.ACTIVE);
    }

    @Test
    void requiresBrandAndKitchenIds() {
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();

        assertThatThrownBy(() -> new BrandKitchen(null, kitchenId))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("brandId is required");
        assertThatThrownBy(() -> new BrandKitchen(brandId, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("kitchenId is required");
    }

    @Test
    void supportsActivateAndDeactivate() {
        BrandKitchen link = new BrandKitchen(UUID.randomUUID(), UUID.randomUUID());
        link.deactivate("seasonal");
        assertThat(link.getStatus()).isEqualTo(BrandKitchenStatus.INACTIVE);
        link.activate();
        assertThat(link.getStatus()).isEqualTo(BrandKitchenStatus.ACTIVE);
        assertThatThrownBy(() -> link.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
    }

    @Test
    void requiresStatusForLifecycleChanges() {
        BrandKitchen link = new BrandKitchen(UUID.randomUUID(), UUID.randomUUID());

        assertThatThrownBy(() -> link.changeStatus(null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
        assertThat(link.getStatus()).isEqualTo(BrandKitchenStatus.ACTIVE);
    }

    @Test
    void usesSkbJpaMappingConventions() throws Exception {
        assertThat(BrandKitchen.class.getAnnotation(Entity.class)).isNotNull();
        Table table = BrandKitchen.class.getAnnotation(Table.class);
        assertThat(table.name()).isEqualTo("brand_kitchens");
        assertThat(table.uniqueConstraints())
                .extracting(UniqueConstraint::name)
                .containsExactly("uq_brand_kitchens_brand_kitchen");
        assertThat(table.uniqueConstraints()[0].columnNames())
                .containsExactly("brand_id", "kitchen_id");

        Constructor<BrandKitchen> constructor = BrandKitchen.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("brandId", "brand_id", false);
        assertField("kitchenId", "kitchen_id", false);
        assertField("status", "status", false);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return BrandKitchen.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
