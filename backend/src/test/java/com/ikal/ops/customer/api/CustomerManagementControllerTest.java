package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerSummary;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.service.CustomerManagementDetailService;
import com.ikal.ops.customer.service.CustomerManagementSearchService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import io.swagger.v3.oas.annotations.Operation;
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
class CustomerManagementControllerTest {
  @Mock private CustomerManagementSearchService searchService;
  @Mock private CustomerManagementDetailService detailService;
  @Mock private CurrentUserResolver currentUserResolver;

  private CurrentUser currentUser;
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    currentUser =
        new CurrentUser(
            UUID.randomUUID(),
            UUID.randomUUID(),
            "customer-manager",
            Set.of("customer.read"),
            Set.of());
    org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
    mockMvc =
        MockMvcBuilders.standaloneSetup(
                new CustomerManagementController(searchService, detailService))
            .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
            .build();
  }

  @Test
  void exposesPaginatedCustomerSearchWithoutClientControlledCompanyId() throws Exception {
    PaginationRequest pagination = new PaginationRequest(0, 25);
    when(searchService.search("سارة", CustomerStatus.ACTIVE, pagination, null, null, currentUser))
        .thenReturn(PageResponse.emptyPage(pagination));

    mockMvc
        .perform(
            get("/api/v1/customers")
                .param("query", "سارة")
                .param("status", "ACTIVE")
                .param("size", "25"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.content").isArray())
        .andExpect(jsonPath("$.data.size").value(25));

    verify(searchService)
        .search("سارة", CustomerStatus.ACTIVE, pagination, null, null, currentUser);
  }

  @Test
  void endpointRequiresCustomerReadAndResponseOmitsIdentityInternals() throws Exception {
    PreAuthorize permission =
        CustomerManagementController.class
            .getDeclaredMethod(
                "searchCustomers",
                CurrentUser.class,
                String.class,
                CustomerStatus.class,
                Integer.class,
                Integer.class,
                String.class,
                String.class)
            .getAnnotation(PreAuthorize.class);
    assertThat(permission.value()).isEqualTo("hasAuthority('customer.read')");
    assertThat(CustomerSummary.class.getRecordComponents())
        .extracting(java.lang.reflect.RecordComponent::getName)
        .doesNotContain(
            "appUserId",
            "ikalCompanyId",
            "normalizedPhoneSearchText",
            "deletedAt",
            "deletedBy",
            "updatedBy",
            "version");
  }

  @Test
  void customerDetailUsesAStableOpenApiOperationId() throws Exception {
    Operation operation =
        CustomerManagementController.class
            .getDeclaredMethod("get", UUID.class, CurrentUser.class)
            .getAnnotation(Operation.class);

    assertThat(operation).isNotNull();
    assertThat(operation.operationId()).isEqualTo("getCustomer");
  }

  @Test
  void acceptsUtf8ArabicCustomerSearchQueryWithoutCorruption() throws Exception {
    String arabicQuery = "\u0633\u0627\u0631\u0629 \u0627\u0644\u0639\u062a\u064a\u0628\u064a";
    PaginationRequest pagination = PaginationRequest.defaults();
    when(searchService.search(arabicQuery, null, pagination, null, null, currentUser))
        .thenReturn(PageResponse.emptyPage(pagination));

    mockMvc
        .perform(
            get("/api/v1/customers")
                .characterEncoding(java.nio.charset.StandardCharsets.UTF_8)
                .param("query", arabicQuery))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true));

    verify(searchService).search(arabicQuery, null, pagination, null, null, currentUser);
  }

  @Test
  void exposesCompanyScopedCustomerDetailWithoutClientControlledCompanyId() throws Exception {
    UUID customerId = UUID.fromString("00000000-0000-4000-8000-000000000050");
    when(detailService.get(customerId, currentUser))
        .thenReturn(
            new ManagementCustomerSummary(
                customerId,
                "سارة العتيبي",
                "********0050",
                "sara@ikal.test",
                CustomerStatus.ACTIVE,
                java.time.Instant.parse("2026-07-30T10:00:00Z")));

    mockMvc
        .perform(get("/api/v1/customers/{id}", customerId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.success").value(true))
        .andExpect(jsonPath("$.data.fullName").value("سارة العتيبي"))
        .andExpect(jsonPath("$.data.phone").value("********0050"))
        .andExpect(jsonPath("$.data.appUserId").doesNotExist());

    verify(detailService).get(customerId, currentUser);
    PreAuthorize permission =
        CustomerManagementController.class
            .getDeclaredMethod("get", UUID.class, CurrentUser.class)
            .getAnnotation(PreAuthorize.class);
    assertThat(permission.value()).isEqualTo("hasAuthority('customer.read')");
  }
}
