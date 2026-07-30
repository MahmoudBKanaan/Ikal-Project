package com.ikal.ops.kitchen.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class KitchenTest {

    @Test
    void createsActiveKitchenWithSkbFields() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();

        Kitchen kitchen = new Kitchen(
                companyId,
                outletId,
                " Main Kitchen ",
                " المطبخ الرئيسي ",
                KitchenType.BRAND_KITCHEN);

        assertThat(kitchen.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(kitchen.getOutletId()).isEqualTo(outletId);
        assertThat(kitchen.belongsToOutlet(outletId)).isTrue();
        assertThat(kitchen.getNameEn()).isEqualTo("Main Kitchen");
        assertThat(kitchen.getNameAr()).isEqualTo("المطبخ الرئيسي");
        assertThat(kitchen.getKitchenType()).isEqualTo(KitchenType.BRAND_KITCHEN);
        assertThat(kitchen.getCapacityLevel()).isNull();
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.ACTIVE);
    }

    @Test
    void requiresSkbConstructorFields() {
        UUID companyId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();

        assertThatThrownBy(() -> new Kitchen(null, outletId, "En", "Ar", KitchenType.BRAND_KITCHEN))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("ikalCompanyId is required");
        assertThatThrownBy(() -> new Kitchen(companyId, null, "En", "Ar", KitchenType.BRAND_KITCHEN))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("outletId is required");
        assertThatThrownBy(() -> new Kitchen(companyId, outletId, " ", "Ar", KitchenType.BRAND_KITCHEN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
        assertThatThrownBy(() -> new Kitchen(companyId, outletId, "En", " ", KitchenType.BRAND_KITCHEN))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameAr is required");
        assertThatThrownBy(() -> new Kitchen(companyId, outletId, "En", "Ar", null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("kitchenType is required");
    }

    @Test
    void supportsLifecycleAndCapacity() {
        Kitchen kitchen = new Kitchen(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Prep",
                "تحضير",
                KitchenType.PREP_KITCHEN);

        kitchen.changeCapacityLevel(3);
        kitchen.changeKitchenType(KitchenType.SHARED_KITCHEN);
        kitchen.rename("Shared Prep", "تحضير مشترك");
        kitchen.deactivate("maintenance");

        assertThat(kitchen.getCapacityLevel()).isEqualTo(3);
        assertThat(kitchen.getKitchenType()).isEqualTo(KitchenType.SHARED_KITCHEN);
        assertThat(kitchen.getNameEn()).isEqualTo("Shared Prep");
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.INACTIVE);

        kitchen.activate();
        kitchen.changeCapacityLevel(null);
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.ACTIVE);
        assertThat(kitchen.getCapacityLevel()).isNull();
    }

    @Test
    void validatesLifecycleAndCapacity() {
        Kitchen kitchen = new Kitchen(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Kitchen",
                "مطبخ",
                KitchenType.CLOUD_KITCHEN);

        assertThatThrownBy(() -> kitchen.deactivate(" "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("reason is required");
        assertThatThrownBy(() -> kitchen.changeStatus(null, null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("target status is required");
        assertThatThrownBy(() -> kitchen.changeKitchenType(null))
                .isInstanceOf(NullPointerException.class)
                .hasMessage("kitchenType is required");
        assertThatThrownBy(() -> kitchen.changeCapacityLevel(-1))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("capacityLevel must be non-negative");
    }

    @Test
    void enforcesActiveAndInactiveStatusLifecycle() {
        Kitchen kitchen = new Kitchen(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Main Kitchen",
                "المطبخ الرئيسي",
                KitchenType.BRAND_KITCHEN);

        assertThat(KitchenStatus.ACTIVE.canTransitionTo(KitchenStatus.INACTIVE)).isTrue();
        assertThat(KitchenStatus.INACTIVE.canTransitionTo(KitchenStatus.ACTIVE)).isTrue();
        assertThat(KitchenStatus.ACTIVE.canTransitionTo(KitchenStatus.ACTIVE)).isFalse();
        assertThat(KitchenStatus.INACTIVE.canTransitionTo(KitchenStatus.INACTIVE)).isFalse();
        assertThat(KitchenStatus.ACTIVE.canTransitionTo(null)).isFalse();

        kitchen.changeStatus(KitchenStatus.INACTIVE, "temporary closure");
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.INACTIVE);

        kitchen.changeStatus(KitchenStatus.INACTIVE, "still closed");
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.INACTIVE);

        kitchen.changeStatus(KitchenStatus.ACTIVE, null);
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.ACTIVE);

        kitchen.changeStatus(KitchenStatus.ACTIVE, null);
        assertThat(kitchen.getStatus()).isEqualTo(KitchenStatus.ACTIVE);
    }

    @Test
    void usesSkbJpaMappingConventions() throws Exception {
        assertThat(Kitchen.class.getAnnotation(Entity.class)).isNotNull();
        assertThat(Kitchen.class.getAnnotation(Table.class).name()).isEqualTo("kitchens");

        Constructor<Kitchen> constructor = Kitchen.class.getDeclaredConstructor();
        assertThat(Modifier.isProtected(constructor.getModifiers())).isTrue();

        assertField("outletId", "outlet_id", false);
        assertField("nameEn", "name_en", false);
        assertField("nameAr", "name_ar", false);
        assertField("kitchenType", "kitchen_type", false);
        assertField("capacityLevel", "capacity_level", true);
        assertField("status", "status", false);

        assertThat(field("kitchenType").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
        assertThat(field("status").getAnnotation(Enumerated.class).value()).isEqualTo(EnumType.STRING);
    }

    @Test
    void kitchenTypeEnumMatchesSkbValues() {
        assertThat(KitchenType.values())
                .containsExactlyInAnyOrder(
                        KitchenType.BRAND_KITCHEN,
                        KitchenType.SHARED_KITCHEN,
                        KitchenType.CLOUD_KITCHEN,
                        KitchenType.PREP_KITCHEN);
    }

    private static Field field(String name) throws NoSuchFieldException {
        return Kitchen.class.getDeclaredField(name);
    }

    private static void assertField(String fieldName, String columnName, boolean nullable)
            throws NoSuchFieldException {
        Column column = field(fieldName).getAnnotation(Column.class);
        assertThat(column).isNotNull();
        assertThat(column.name()).isEqualTo(columnName);
        assertThat(column.nullable()).isEqualTo(nullable);
    }
}
