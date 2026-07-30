package com.ikal.ops.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.dto.OrderTransitionResult;
import com.ikal.ops.order.service.OrderAcceptanceService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class OrderAcceptanceControllerTest {
    @Mock private OrderAcceptanceService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "order-manager",
                Set.of("orders.order.accept"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderAcceptanceController(service))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void acceptsOrderThroughRequestedRoute() throws Exception {
        UUID orderId = UUID.randomUUID();
        Instant changedAt = Instant.parse("2026-07-14T12:00:00Z");
        when(service.acceptOrder(orderId, user)).thenReturn(
                new OrderTransitionResult(orderId, OrderStatus.ACCEPTED, changedAt));

        mockMvc.perform(post("/api/v1/orders/{id}/accept", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.data.changedAt").value(changedAt.toString()));
        verify(service).acceptOrder(orderId, user);
    }

    @Test
    void endpointRequiresAnAuthenticatedPrincipal() throws Exception {
        PreAuthorize annotation = OrderAcceptanceController.class
                .getDeclaredMethod("accept", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority('orders.order.accept')");
    }

    @Test
    void rejectsMalformedOrderIdBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/orders/not-a-uuid/accept"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
