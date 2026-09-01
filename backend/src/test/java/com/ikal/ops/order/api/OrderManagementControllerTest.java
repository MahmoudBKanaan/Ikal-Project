package com.ikal.ops.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.order.dto.ManagementOrderDetail;
import com.ikal.ops.order.dto.CashierMenuResponse;
import com.ikal.ops.order.dto.CashierOrderResponse;
import com.ikal.ops.order.dto.CreateCashierOrderRequest;
import com.ikal.ops.order.service.ManagementOrderDetailService;
import com.ikal.ops.order.service.CashierMenuService;
import com.ikal.ops.order.service.CashierOrderService;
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
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class OrderManagementControllerTest {
    @Mock private ManagementOrderDetailService detailService;
    @Mock private CashierOrderService cashierOrderService;
    @Mock private CashierMenuService cashierMenuService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("orders.order.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new OrderManagementController(detailService, cashierOrderService, cashierMenuService))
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
    void returnsVersionedAllowedActionsForStaleWriteProtection() throws Exception {
        UUID orderId = UUID.randomUUID();
        ManagementOrderDetail detail = org.mockito.Mockito.mock(
                ManagementOrderDetail.class);
        when(detail.version()).thenReturn(7L);
        when(detail.validActions()).thenReturn(List.of(
                com.ikal.ops.order.dto.OrderManagementAction.ACCEPT));
        when(detailService.getOrder(orderId, user)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/orders/{id}/allowed-actions", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.version").value(7))
                .andExpect(jsonPath("$.data.validActions[0]").value("ACCEPT"));
    }

    @Test
    void rejectsMalformedOrderIdBeforeDetailLookup() throws Exception {
        mockMvc.perform(get("/api/v1/orders/not-a-uuid"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(detailService);
    }

    @Test
    void loadsCashierMenuFromTheExactOutletWithoutRequiringABrandQuery() throws Exception {
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID salesChannelId = UUID.randomUUID();
        when(cashierMenuService.getMenu(outletId, "en", user))
                .thenReturn(new CashierMenuResponse(
                        brandId, outletId, salesChannelId, List.of(), List.of()));

        mockMvc.perform(get("/api/v1/orders/cashier-menu")
                        .queryParam("outletId", outletId.toString())
                        .queryParam("locale", "en"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.outletId").value(outletId.toString()));

        verify(cashierMenuService).getMenu(outletId, "en", user);
    }

    @Test
    void createsCashierOrderWithReplayProtectionAndSelectionOnlyInput() throws Exception {
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(cashierOrderService.create(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.eq("cashier-test-key"),
                org.mockito.ArgumentMatchers.eq(user)))
                .thenReturn(new CashierOrderResponse(
                        orderId, "IK-1001", com.ikal.ops.order.domain.OrderStatus.PLACED,
                        brandId, outletId, "20.00", "0.00", "3.00", "23.00", "SAR", null,
                        new CashierOrderResponse.BillPrintSummary(
                                UUID.randomUUID(), "QUEUED", "Front counter")));

        mockMvc.perform(post("/api/v1/orders")
                        .header("Idempotency-Key", "cashier-test-key")
                        .contentType("application/json")
                        .content("""
                                {
                                  "brandId":"%s",
                                  "outletId":"%s",
                                  "orderType":"DINE_IN",
                                  "paymentMethod":"CASH",
                                  "items":[{"menuItemId":"%s","quantity":2,
                                    "modifierIds":[],"specificationOptionIds":[]}]
                                }
                                """.formatted(brandId, outletId, itemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(orderId.toString()))
                .andExpect(jsonPath("$.data.grandTotal").value("23.00"))
                .andExpect(jsonPath("$.data.billPrint.status").value("QUEUED"))
                .andExpect(jsonPath("$.data.billPrint.printerName").value("Front counter"));

        ArgumentCaptor<CreateCashierOrderRequest> request =
                ArgumentCaptor.forClass(CreateCashierOrderRequest.class);
        verify(cashierOrderService).create(request.capture(),
                org.mockito.ArgumentMatchers.eq("cashier-test-key"),
                org.mockito.ArgumentMatchers.eq(user));
        assertThat(request.getValue().items()).hasSize(1);
        assertThat(request.getValue().items().getFirst().quantity()).isEqualTo(2);
    }

    @Test
    void rejectsCashierOrderWithoutIdempotencyKey() throws Exception {
        mockMvc.perform(post("/api/v1/orders")
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(cashierOrderService);
    }
}
