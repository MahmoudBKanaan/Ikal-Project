package com.ikal.ops.inventory.api;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;
import java.util.*;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@Tag("architecture")
class InventoryApiContractTest {
  private record Route(
      String method,
      Class<? extends Annotation> mapping,
      String path,
      String permission,
      boolean idempotent) {}

  @Test
  void exposesAllCanonicalKbInventoryOperations() {
    assertThat(InventoryController.class.getAnnotation(RequestMapping.class).value())
        .containsExactly("/api/v1/inventory");
    List<Route> routes =
        List.of(
            new Route("searchInventoryItems", GetMapping.class, "/items", "inventory.read", false),
            new Route("createInventoryItem", PostMapping.class, "/items", "inventory.manage", true),
            new Route("getInventoryItem", GetMapping.class, "/items/{id}", "inventory.read", false),
            new Route(
                "updateInventoryItem", PatchMapping.class, "/items/{id}", "inventory.manage", true),
            new Route(
                "searchStorageLocations", GetMapping.class, "/locations", "inventory.read", false),
            new Route(
                "createStorageLocation", PostMapping.class, "/locations", "inventory.manage", true),
            new Route(
                "updateStorageLocation",
                PatchMapping.class,
                "/locations/{id}",
                "inventory.manage",
                true),
            new Route("searchInventoryLots", GetMapping.class, "/lots", "inventory.read", false),
            new Route("createInventoryLot", PostMapping.class, "/lots", "inventory.manage", true),
            new Route(
                "updateInventoryLot", PatchMapping.class, "/lots/{id}", "inventory.manage", true),
            new Route(
                "getInventoryBalances", GetMapping.class, "/balances", "inventory.read", false),
            new Route(
                "searchStockMovements", GetMapping.class, "/movements", "inventory.read", false),
            new Route(
                "createStockAdjustment",
                PostMapping.class,
                "/movements/adjustments",
                "inventory.manage",
                true),
            new Route(
                "transferStock",
                PostMapping.class,
                "/movements/transfers",
                "inventory.manage",
                true),
            new Route("searchStockCounts", GetMapping.class, "/counts", "inventory.read", false),
            new Route("startStockCount", PostMapping.class, "/counts", "inventory.manage", true),
            new Route(
                "recordStockCountLine",
                PostMapping.class,
                "/counts/{id}/lines",
                "inventory.manage",
                true),
            new Route(
                "completeStockCount",
                PostMapping.class,
                "/counts/{id}/complete",
                "inventory.manage",
                true));
    routes.forEach(InventoryApiContractTest::assertRoute);
  }

  private static void assertRoute(Route route) {
    Method method =
        Arrays.stream(InventoryController.class.getDeclaredMethods())
            .filter(value -> value.getName().equals(route.method()))
            .findFirst()
            .orElseThrow();
    assertThat(path(method, route.mapping())).containsExactly(route.path());
    assertThat(method.getAnnotation(PreAuthorize.class).value())
        .isEqualTo("hasAuthority('" + route.permission() + "')");
    if (route.idempotent())
      assertThat(
              Arrays.stream(method.getParameterAnnotations())
                  .flatMap(Arrays::stream)
                  .filter(RequestHeader.class::isInstance)
                  .map(RequestHeader.class::cast)
                  .anyMatch(header -> header.value().equals("Idempotency-Key")))
          .isTrue();
  }

  private static String[] path(Method method, Class<? extends Annotation> type) {
    Annotation mapping = method.getAnnotation(type);
    if (mapping instanceof GetMapping value) return value.value();
    if (mapping instanceof PostMapping value) return value.value();
    if (mapping instanceof PatchMapping value) return value.value();
    throw new AssertionError("unsupported mapping");
  }
}
