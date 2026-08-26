package com.ikal.ops.order.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.order.domain.OrderStatus;
import com.ikal.ops.order.domain.OrderType;
import com.ikal.ops.order.dto.ManagementOrderSummary;
import com.ikal.ops.order.dto.OrderSearchQuery;
import com.ikal.ops.order.service.ManagementOrderSearchService;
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
class OrderSearchControllerTest {
    @Mock private ManagementOrderSearchService searchService;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("orders.order.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new OrderSearchController(searchService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsOrdersThroughSkbRouteWithPaginationDefaults() throws Exception {
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null, null, null,
                null, null, null, null, pagination);
        when(searchService.search(query, user)).thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/orders"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray())
                .andExpect(jsonPath("$.data.page").value(0))
                .andExpect(jsonPath("$.data.size").value(20));
        verify(searchService).search(query, user);
    }

    @Test
    void forwardsAllowlistedManagementFilters() throws Exception {
        UUID brand = UUID.randomUUID();
        UUID kitchen = UUID.randomUUID();
        UUID customer = UUID.randomUUID();
        Instant from = Instant.parse("2026-07-01T00:00:00Z");
        Instant to = Instant.parse("2026-07-14T23:59:59Z");
        PaginationRequest pagination = new PaginationRequest(1, 25);
        OrderSearchQuery query = new OrderSearchQuery(null, brand, null, kitchen, customer, null,
                OrderStatus.READY, OrderType.PICKUP, from, to, pagination);
        when(searchService.search(query, user)).thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/orders")
                        .param("brandId", brand.toString()).param("kitchenId", kitchen.toString())
                        .param("customerId", customer.toString()).param("status", "READY")
                        .param("orderType", "PICKUP").param("placedFrom", from.toString())
                        .param("placedTo", to.toString()).param("page", "1").param("size", "25"))
                .andExpect(status().isOk());
        verify(searchService).search(query, user);
    }

    @Test
    void forwardsTheOperationalStatusGroupWithoutInventingADomainStatus() throws Exception {
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null,
                null, null, null, true, null, null, null, null, pagination);
        when(searchService.search(query, user)).thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/orders").param("operational", "true"))
                .andExpect(status().isOk());

        verify(searchService).search(query, user);
    }

    @Test
    void forwardsArabicCustomerNameOrPhoneQueryWithoutEncodingLoss() throws Exception {
        String arabicQuery = "أَحــمد ٠٥٠١٢٣٤٥٦٧";
        PaginationRequest pagination = PaginationRequest.defaults();
        OrderSearchQuery query = new OrderSearchQuery(null, null, null, null, null, null,
                null, null, null, null, arabicQuery, pagination);
        when(searchService.search(query, user)).thenReturn(PageResponse.emptyPage(pagination));

        mockMvc.perform(get("/api/v1/orders")
                        .param("query", arabicQuery)
                        .characterEncoding("UTF-8"))
                .andExpect(status().isOk());

        verify(searchService).search(query, user);
    }

    @Test
    void endpointRequiresAuthentication() throws Exception {
        PreAuthorize annotation = java.util.Arrays.stream(
                        OrderSearchController.class.getDeclaredMethods())
                .filter(method -> method.getName().equals("search"))
                .findFirst().orElseThrow().getAnnotation(PreAuthorize.class);
        assertThat(annotation.value()).isEqualTo("hasAuthority('orders.order.read')");
    }

    @Test
    void rejectsUnsupportedStatusBeforeSearchInvocation() throws Exception {
        mockMvc.perform(get("/api/v1/orders").param("status", "UNKNOWN"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(searchService);
    }
}
