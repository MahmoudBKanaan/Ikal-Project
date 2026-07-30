package com.ikal.ops.order.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderCompletionService;
import com.ikal.ops.order.service.OrderKitchenDispatchService;
import com.ikal.ops.order.service.OrderPreparingService;
import com.ikal.ops.order.service.OrderReadyService;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("unit")
class KitchenOrderFinancialTotalsAccessTest {

    @Test
    void repricingIsNotExposedOutsideTheOrderDomain() throws Exception {
        Method reprice = Order.class.getDeclaredMethod("reprice", BigDecimal.class,
                BigDecimal.class, BigDecimal.class, BigDecimal.class, BigDecimal.class);

        assertThat(Modifier.isPublic(reprice.getModifiers())).isFalse();
        assertThat(Modifier.isProtected(reprice.getModifiers())).isFalse();
    }

    @Test
    void kitchenLifecycleServiceContractsAcceptNoFinancialValues() {
        assertTransitionContract(OrderKitchenDispatchService.class, "sendToKitchen");
        assertTransitionContract(OrderPreparingService.class, "markPreparing");
        assertTransitionContract(OrderReadyService.class, "markReady");
        assertTransitionContract(OrderCompletionService.class, "completeOrder");
    }

    @Test
    void kitchenLifecycleTransitionsPreserveAllAuthoritativeTotals() {
        Order order = new Order(UUID.randomUUID(), null, UUID.randomUUID(), UUID.randomUUID(),
                UUID.randomUUID(), null, UUID.randomUUID(), OrderType.PICKUP,
                new BigDecimal("100.0000"), new BigDecimal("10.0000"),
                new BigDecimal("5.0000"), new BigDecimal("14.2500"),
                new BigDecimal("109.2500"), "SAR", null);

        order.place(Instant.parse("2026-07-14T12:00:00Z"));
        order.accept();
        order.sendToKitchen();
        assertTotals(order);
        order.markPreparing();
        assertTotals(order);
        order.markReady();
        assertTotals(order);
        order.complete();
        assertTotals(order);
    }

    private static void assertTransitionContract(Class<?> serviceType, String methodName) {
        Method method = Arrays.stream(serviceType.getMethods())
                .filter(candidate -> candidate.getName().equals(methodName))
                .findFirst()
                .orElseThrow();
        assertThat(method.getReturnType()).isEqualTo(OrderTransitionResult.class);
        assertThat(Arrays.stream(method.getParameterTypes()).toList())
                .doesNotContain(BigDecimal.class);
        assertThat(Arrays.stream(method.getParameterTypes())
                .map(Class::getSimpleName).toList())
                .doesNotContain("OrderPricingResult", "CreatePricedOrderRequest");
    }

    private static void assertTotals(Order order) {
        assertThat(order.getSubtotal()).isEqualByComparingTo("100.0000");
        assertThat(order.getDiscountTotal()).isEqualByComparingTo("10.0000");
        assertThat(order.getDeliveryFee()).isEqualByComparingTo("5.0000");
        assertThat(order.getTaxTotal()).isEqualByComparingTo("14.2500");
        assertThat(order.getGrandTotal()).isEqualByComparingTo("109.2500");
        assertThat(order.getCurrency()).isEqualTo("SAR");
    }
}
