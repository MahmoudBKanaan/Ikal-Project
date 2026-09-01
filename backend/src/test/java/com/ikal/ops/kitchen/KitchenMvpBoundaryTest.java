package com.ikal.ops.kitchen;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.service.KitchenService;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class KitchenMvpBoundaryTest {
    private static final Set<String> DEFERRED_PRODUCTION_TERMS = Set.of(
            "ticket", "batch", "printer", "inventory", "stock",
            "ingredient", "procurement", "waste", "schedule");

    @Test
    void kitchenEntityContainsOnlySkbMvpOperatingFields() {
        assertThat(fieldNames(Kitchen.class)).containsExactlyInAnyOrder(
                "outletId", "nameEn", "nameAr", "routingKey", "kitchenType", "capacityLevel", "status");
        assertThat(fieldNames(BrandKitchen.class)).containsExactlyInAnyOrder(
                "brandId", "kitchenId", "priority", "status");
    }

    @Test
    void kitchenServiceIsLimitedToManagementAndBrandRoutingOperations() {
        assertThat(Arrays.stream(KitchenService.class.getDeclaredMethods())
                .map(Method::getName)).contains(
                        "createKitchen", "updateKitchen", "getKitchen", "searchKitchens",
                        "activateKitchen", "deactivateKitchen", "listStations",
                        "createStation", "updateStation", "deactivateStation");
    }

    @Test
    void kitchenModelAndServiceExposeNoDeferredProductionExecutionConcepts() {
        String exposedNames = (fieldNames(Kitchen.class) + " "
                + fieldNames(BrandKitchen.class) + " "
                + Arrays.stream(KitchenService.class.getDeclaredMethods())
                        .map(Method::getName).collect(Collectors.joining(" ")))
                .toLowerCase(Locale.ROOT);

        assertThat(DEFERRED_PRODUCTION_TERMS)
                .noneMatch(exposedNames::contains);
    }

    private static Set<String> fieldNames(Class<?> type) {
        return Arrays.stream(type.getDeclaredFields())
                .map(Field::getName)
                .collect(Collectors.toSet());
    }
}
