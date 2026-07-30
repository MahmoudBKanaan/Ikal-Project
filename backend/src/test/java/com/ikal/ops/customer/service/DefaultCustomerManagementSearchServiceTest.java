package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.search.PhoneOrderNumberNormalizationService;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerManagementSearchServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerManagementPermissionPolicy permissionPolicy;
    @Mock private PhoneOrderNumberNormalizationService numberNormalization;

    @Test
    void searchesArabicNameInsideAuthenticatedCompanyScope() {
        CurrentUser manager = manager();
        PaginationRequest pagination = new PaginationRequest(0, 20);
        Customer customer = new Customer(
                manager.ikalCompanyId(), null, "سارة العتيبي", "+966500000050", null);
        when(customerRepository.searchManagementCustomersNormalized(
                manager.ikalCompanyId(), CustomerStatus.ACTIVE, "ساره", null, "سارة",
                pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(customer),
                        pagination.toPageable(), 1));
        when(permissionPolicy.canReadSensitive(manager)).thenReturn(false);

        PageResponse<ManagementCustomerSummary> result =
                service()
                        .search("  سارة  ", CustomerStatus.ACTIVE, pagination, manager);

        assertThat(result.content()).singleElement()
                .extracting(ManagementCustomerSummary::fullName)
                .isEqualTo("سارة العتيبي");
        assertThat(result.content()).singleElement()
                .extracting(ManagementCustomerSummary::phone)
                .isEqualTo("********0050");
        verify(permissionPolicy).requireRead(manager);
        verify(customerRepository).searchManagementCustomersNormalized(
                manager.ikalCompanyId(), CustomerStatus.ACTIVE, "ساره", null, "سارة",
                pagination.toPageable());
    }

    @Test
    void convertsBlankQueryToUnfilteredCompanySearch() {
        CurrentUser manager = manager();
        PaginationRequest pagination = PaginationRequest.defaults();
        when(customerRepository.searchManagementCustomersNormalized(
                manager.ikalCompanyId(), null, null, null, null, pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(), pagination.toPageable(), 0));

        assertThat(service().search("  ", null, pagination, manager)
                .content()).isEmpty();
    }

    @Test
    void returnsFullPhoneOnlyWithSensitiveReadPermission() {
        CurrentUser manager = manager();
        PaginationRequest pagination = PaginationRequest.defaults();
        Customer customer = new Customer(
                manager.ikalCompanyId(), null, "Customer", "+966500000051", null);
        when(permissionPolicy.canReadSensitive(manager)).thenReturn(true);
        when(customerRepository.searchManagementCustomersNormalized(
                manager.ikalCompanyId(), null, null, null, null, pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(customer),
                        pagination.toPageable(), 1));

        PageResponse<ManagementCustomerSummary> result =
                service()
                        .search(null, null, pagination, manager);

        assertThat(result.content()).singleElement()
                .extracting(ManagementCustomerSummary::phone)
                .isEqualTo("+966500000051");
    }

    @Test
    void preservesOriginalArabicDisplayNameWhenNormalizedVariantMatches() {
        CurrentUser manager = manager();
        PaginationRequest pagination = PaginationRequest.defaults();
        String normalizedQuery = "\u0627\u062d\u0645\u062f";
        String originalDisplayName = "\u0623\u062d\u0645\u062f \u0627\u0644\u0639\u062a\u064a\u0628\u064a";
        Customer customer = new Customer(
                manager.ikalCompanyId(), null, originalDisplayName, "+966500000052", null);
        when(customerRepository.searchManagementCustomersNormalized(
                manager.ikalCompanyId(), null, normalizedQuery, null, normalizedQuery,
                pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(customer),
                        pagination.toPageable(), 1));

        PageResponse<ManagementCustomerSummary> result =
                service()
                        .search(normalizedQuery, null, pagination, manager);

        assertThat(result.content()).singleElement()
                .extracting(ManagementCustomerSummary::fullName)
                .isEqualTo(originalDisplayName);
        verify(customerRepository).searchManagementCustomersNormalized(
                manager.ikalCompanyId(), null, normalizedQuery, null, normalizedQuery,
                pagination.toPageable());
    }

    @Test
    void normalizesArabicPhoneNumeralsForCustomerSearch() {
        CurrentUser manager = manager();
        PaginationRequest pagination = PaginationRequest.defaults();
        String query = "٠٥٠١٢٣٤٥٦٧";
        when(numberNormalization.normalizePhone(query)).thenReturn("966501234567");
        when(customerRepository.searchManagementCustomersNormalized(
                manager.ikalCompanyId(), null, query, "966501234567", query,
                pagination.toPageable()))
                .thenReturn(new PageImpl<>(java.util.List.of(), pagination.toPageable(), 0));

        assertThat(service().search(query, null, pagination, manager).content()).isEmpty();

        verify(customerRepository).searchManagementCustomersNormalized(
                manager.ikalCompanyId(), null, query, "966501234567", query,
                pagination.toPageable());
    }

    @Test
    void deniedManagerCannotSearchOrProbeSensitivePermission() {
        CurrentUser manager = manager();
        doThrow(new AccessDeniedException("Missing permission: customer.read"))
                .when(permissionPolicy).requireRead(manager);

        assertThatThrownBy(() -> service().search(
                        "customer", CustomerStatus.ACTIVE, PaginationRequest.defaults(), manager))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: customer.read");

        verify(customerRepository, never()).searchManagementCustomersNormalized(
                any(), any(), any(), any(), any(), any());
        verify(permissionPolicy, never()).canReadSensitive(any());
    }

    private static CurrentUser manager() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer-manager",
                Set.of("customer.read"), Set.of());
    }

    private DefaultCustomerManagementSearchService service() {
        return new DefaultCustomerManagementSearchService(
                customerRepository, permissionPolicy, numberNormalization);
    }
}
