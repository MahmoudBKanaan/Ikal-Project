package com.ikal.ops.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.service.ManagementOrderDetailService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.List;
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

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class OrderManagementControllerTest {
    @Mock private ManagementOrderDetailService detailService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("orders.order.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new OrderManagementController(detailService))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void getsOrderByIdThroughScopedDetailService() throws Exception {
        UUID orderId = UUID.randomUUID();
        ManagementOrderDetail detail = new ManagementOrderDetail(orderId, null,
                UUID.randomUUID(), null, null, null, UUID.randomUUID(), null, null,
                null, null, null, null, null, "SAR", null, null, null, List.of());
        when(detailService.getOrder(orderId, user)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(orderId.toString()))
                .andExpect(jsonPath("$.data.items").isArray());

        verify(detailService).getOrder(orderId, user);
    }

    @Test
    void routeRequiresAuthentication() throws Exception {
        PreAuthorize annotation = OrderManagementController.class
                .getDeclaredMethod("getOrder", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(annotation.value()).isEqualTo("hasAuthority('orders.order.read')");
    }

    @Test
    void rejectsMalformedOrderIdBeforeDetailLookup() throws Exception {
        mockMvc.perform(get("/api/v1/orders/not-a-uuid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(detailService);
    }
}
