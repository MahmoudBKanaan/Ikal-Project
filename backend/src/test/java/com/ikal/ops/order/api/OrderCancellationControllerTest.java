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
import com.ikal.ops.order.service.OrderCancellationService;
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
class OrderCancellationControllerTest {
    @Mock private OrderCancellationService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "order-manager",
                Set.of("orders.order.cancel"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderCancellationController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void cancelsOrderThroughSkbRoute() throws Exception {
        UUID orderId = UUID.randomUUID();
        Instant changedAt = Instant.parse("2026-07-14T12:00:00Z");
        when(service.cancelOrder(orderId, user, "Customer request")).thenReturn(
                new OrderTransitionResult(orderId, OrderStatus.CANCELLED, changedAt));
        mockMvc.perform(post("/api/v1/orders/{id}/cancel", orderId)
                        .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Customer request\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.changedAt").value(changedAt.toString()));
        verify(service).cancelOrder(orderId, user, "Customer request");
    }

    @Test
    void endpointRequiresAuthentication() throws Exception {
        PreAuthorize annotation = OrderCancellationController.class
                .getDeclaredMethod("cancel", UUID.class,
                        com.ikal.ops.order.dto.OrderCancelRequest.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("hasAuthority('orders.order.cancel')");
    }

    @Test
    void rejectsMalformedOrderIdBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/orders/not-a-uuid/cancel"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
