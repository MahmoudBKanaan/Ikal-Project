package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.service.CustomerOrderCancellationRequestService;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.dto.OrderTransitionResult;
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
class CustomerOrderCancellationControllerTest {
    @Mock private CustomerOrderCancellationRequestService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new CustomerOrderCancellationController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void requestsCancellationThroughSkbCustomerRoute() throws Exception {
        UUID orderId = UUID.randomUUID();
        Instant changedAt = Instant.parse("2026-07-14T12:00:00Z");
        when(service.requestCancellation(orderId, user)).thenReturn(
                new OrderTransitionResult(orderId, OrderStatus.CANCELLED, changedAt));
        mockMvc.perform(post("/api/v1/customer/orders/{id}/cancel-request", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.status").value("CANCELLED"))
                .andExpect(jsonPath("$.data.changedAt").value(changedAt.toString()));
        verify(service).requestCancellation(orderId, user);
    }

    @Test
    void endpointRequiresAuthentication() throws Exception {
        PreAuthorize annotation = CustomerOrderCancellationController.class
                .getDeclaredMethod("requestCancellation", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(annotation).isNotNull();
        assertThat(annotation.value()).isEqualTo("isAuthenticated()");
    }

    @Test
    void rejectsMalformedOrderIdBeforeServiceInvocation() throws Exception {
        mockMvc.perform(post("/api/v1/customer/orders/not-a-uuid/cancel-request"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
