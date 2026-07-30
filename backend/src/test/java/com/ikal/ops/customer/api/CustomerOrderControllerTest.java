package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.service.CustomerOrderListService;
import com.ikal.ops.order.dto.CustomerOrderSummary;
import com.ikal.ops.order.dto.CustomerOrderSearchQuery;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.Set;
import java.util.UUID;
import java.time.Instant;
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
class CustomerOrderControllerTest {
    @Mock private CustomerOrderListService orderListService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerOrderController(orderListService))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsCurrentCustomersOrdersWithBoundedPagination() throws Exception {
        PaginationRequest pagination = new PaginationRequest(0, 25);
        CustomerOrderSearchQuery query = CustomerOrderSearchQuery.unfiltered(pagination);
        when(orderListService.search(query, currentUser))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/customer/orders").param("page", "0").param("size", "25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(25));

        verify(orderListService).search(query, currentUser);
    }

    @Test
    void usesGlobalPaginationDefaultsWhenParametersAreOmitted() throws Exception {
        PaginationRequest pagination = PaginationRequest.defaults();
        CustomerOrderSearchQuery query = CustomerOrderSearchQuery.unfiltered(pagination);
        when(orderListService.search(query, currentUser))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/customer/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20));

        verify(orderListService).search(query, currentUser);
    }

    @Test
    void forwardsAllowlistedCustomerOrderSearchFilters() throws Exception {
        UUID brandId = UUID.randomUUID();
        Instant from = Instant.parse("2026-07-01T00:00:00Z");
        Instant to = Instant.parse("2026-07-14T23:59:59Z");
        PaginationRequest pagination = new PaginationRequest(0, 10);
        CustomerOrderSearchQuery query = new CustomerOrderSearchQuery(
                brandId, OrderStatus.COMPLETED, OrderType.DELIVERY,
                from, to, pagination);
        when(orderListService.search(query, currentUser))
                .thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/customer/orders")
                        .param("brandId", brandId.toString())
                        .param("status", "COMPLETED")
                        .param("orderType", "DELIVERY")
                        .param("placedFrom", from.toString())
                        .param("placedTo", to.toString())
                        .param("page", "0").param("size", "10"))
                .andExpect(status().isOk());

        verify(orderListService).search(query, currentUser);
    }

    @Test
    void endpointRequiresAuthenticationAndProjectionExcludesSensitiveFields() throws Exception {
        PreAuthorize security = CustomerOrderController.class.getDeclaredMethod(
                        "list", CurrentUser.class, UUID.class, OrderStatus.class,
                        OrderType.class, Instant.class, Instant.class,
                        Integer.class, Integer.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(security.value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerOrderSummary.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("customerId", "legalEntityId", "kitchenId", "customerNote",
                        "subtotal", "discountTotal", "deliveryFee", "taxTotal",
                        "paymentProviderReference", "deletedAt");
    }
}
