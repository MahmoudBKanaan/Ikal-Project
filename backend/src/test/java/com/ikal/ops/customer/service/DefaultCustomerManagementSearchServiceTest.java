package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@ExtendWith(MockitoExtension.class)
class DefaultCustomerManagementSearchServiceTest {
  @Mock CustomerRepository customers;
  @Mock CustomerManagementPermissionPolicy permissions;
  @Mock PhoneOrderNumberNormalizationService numbers;

  @Test
  void returnsAlwaysMaskedRowsWithStableAllowlistedSort() {
    CurrentUser user =
        new CurrentUser(
            UUID.randomUUID(),
            UUID.randomUUID(),
            "manager",
            Set.of("customer.read", "customer.sensitive.read"),
            Set.of());
    Customer customer =
        new Customer(user.ikalCompanyId(), null, "سارة", "+966500001234", "sara@example.com");
    when(customers.searchManagementCustomersNormalized(
            eq(user.ikalCompanyId()), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
        .thenAnswer(
            invocation -> {
              Pageable pageable = invocation.getArgument(5);
              assertThat(pageable.getSort().toString()).isEqualTo("fullName: ASC,id: ASC");
              return new PageImpl<>(List.of(customer), pageable, 1);
            });
    var result =
        new DefaultCustomerManagementSearchService(customers, permissions, numbers)
            .search(null, null, PaginationRequest.defaults(), "fullName", "ASC", user);
    assertThat(result.content())
        .singleElement()
        .satisfies(
            row -> {
              assertThat(row.maskedPhone()).isEqualTo("********1234");
              assertThat(row.maskedEmail()).isEqualTo("s***@example.com");
            });
    verify(permissions).requireRead(user);
    verify(permissions, never()).canReadSensitive(any());
  }
}
