package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.dto.CustomerOrderDetailResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderItemResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderModifierResponse;
import com.ikal.ops.customer.dto.CustomerOrderDetailResponse.CustomerOrderSpecificationResponse;
import com.ikal.ops.customer.service.CustomerOrderDetailService;
import com.ikal.ops.order.domain.OrderItemStatus;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.math.BigDecimal;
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

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class CustomerOrderDetailControllerTest {
    @Mock private CustomerOrderDetailService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerOrderDetailController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void returnsCustomerOrderThroughSkbRoute() throws Exception {
        UUID orderId = UUID.randomUUID();
        CustomerOrderDetailResponse detail = new CustomerOrderDetailResponse(orderId,
                UUID.randomUUID(), null, UUID.randomUUID(), null, null, null, null,
                null, null, null, "SAR", null, null, null, List.of());
        when(service.getOrder(orderId, user)).thenReturn(detail);
        mockMvc.perform(get("/api/v1/customer/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(orderId.toString()))
                .andExpect(jsonPath("$.data.items").isArray());
        verify(service).getOrder(orderId, user);
    }

    @Test
    void returnsArabicItemAndModifierSnapshotsWithoutAlteration() throws Exception {
        UUID orderId = UUID.randomUUID();
        CustomerOrderModifierResponse modifier = new CustomerOrderModifierResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Extra tahini", "طحينة إضافية",
                new BigDecimal("2.5000"));
        CustomerOrderSpecificationResponse specification =
                new CustomerOrderSpecificationResponse(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(),
                        "Size", "الحجم", "Big", "كبير", new BigDecimal("2.0000"));
        CustomerOrderItemResponse item = new CustomerOrderItemResponse(
                UUID.randomUUID(), UUID.randomUUID(), "Chicken kabsa", "كبسة دجاج",
                1, new BigDecimal("28.5000"), new BigDecimal("28.5000"),
                OrderItemStatus.PENDING, List.of(modifier), List.of(specification));
        CustomerOrderDetailResponse detail = new CustomerOrderDetailResponse(orderId,
                UUID.randomUUID(), null, UUID.randomUUID(), null, null, null, null,
                null, null, null, "SAR", null, null, null, List.of(item));
        when(service.getOrder(orderId, user)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/customer/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.items[0].nameAr").value("كبسة دجاج"))
                .andExpect(jsonPath("$.data.items[0].modifiers[0].nameAr")
                        .value("طحينة إضافية"))
                .andExpect(jsonPath("$.data.items[0].specifications[0].optionNameAr")
                        .value("كبير"))
                .andExpect(jsonPath("$.data.items[0].specifications[0].priceDelta")
                        .value(2.0));
    }

    @Test
    void endpointRequiresAuthentication() throws Exception {
        PreAuthorize annotation = CustomerOrderDetailController.class
                .getDeclaredMethod("getOrder", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(annotation.value()).isEqualTo("isAuthenticated()");
    }

    @Test
    void rejectsMalformedOrderIdBeforeServiceInvocation() throws Exception {
        mockMvc.perform(get("/api/v1/customer/orders/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
