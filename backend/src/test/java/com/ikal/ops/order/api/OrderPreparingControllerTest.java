package com.ikal.ops.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderPreparingService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class OrderPreparingControllerTest {
    @Test
    void exposesPreparingTransitionWithCanonicalPermission() throws Exception {
        OrderPreparingService service = org.mockito.Mockito.mock(OrderPreparingService.class);
        CurrentUserResolver resolver = org.mockito.Mockito.mock(CurrentUserResolver.class);
        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("orders.order.manage"), Set.of());
        when(resolver.currentUser()).thenReturn(user);
        UUID id = UUID.randomUUID();
        Instant changedAt = Instant.parse("2026-08-17T12:00:00Z");
        when(service.markPreparing(id, user)).thenReturn(
                new OrderTransitionResult(id, OrderStatus.PREPARING, changedAt));

        MockMvcBuilders.standaloneSetup(new OrderPreparingController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(resolver))
                .build().perform(post("/api/v1/orders/{id}/preparing", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("PREPARING"));
        verify(service).markPreparing(id, user);
        PreAuthorize guard = OrderPreparingController.class
                .getDeclaredMethod("markPreparing", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(guard.value()).isEqualTo("hasAuthority('orders.order.manage')");
    }
}
