package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import com.ikal.ops.complaint.repository.CustomerComplaintReadRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerComplaintListServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerComplaintReadRepository complaintRepository;
    @Mock private Customer customer;

    @Test
    void listsComplaintsOnlyByServerResolvedCustomerId() {
        UUID customerId = UUID.randomUUID();
        CurrentUser user = user();
        PaginationRequest pagination = new PaginationRequest(0, 20);
        PageResponse<CustomerComplaintSummary> expected = PageResponse.emptyPage(pagination);
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(user.ikalCompanyId());
        when(customer.getId()).thenReturn(customerId);
        when(complaintRepository.findByCustomerId(customerId, pagination)).thenReturn(expected);

        assertThat(new DefaultCustomerComplaintListService(
                customerRepository, complaintRepository).list(pagination, user)).isSameAs(expected);
        verify(complaintRepository).findByCustomerId(customerId, pagination);
    }

    @Test
    void rejectsCrossCompanyCustomerBeforeComplaintQuery() {
        CurrentUser user = user();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(customer.getIkalCompanyId()).thenReturn(UUID.randomUUID());

        assertThatThrownBy(() -> new DefaultCustomerComplaintListService(
                customerRepository, complaintRepository)
                .list(PaginationRequest.defaults(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(complaintRepository, org.mockito.Mockito.never())
                .findByCustomerId(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any());
    }

    @Test
    void missingCustomerProfileDoesNotLeakWhetherComplaintsExist() {
        CurrentUser user = user();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> new DefaultCustomerComplaintListService(
                customerRepository, complaintRepository)
                .list(PaginationRequest.defaults(), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(complaintRepository, org.mockito.Mockito.never())
                .findByCustomerId(org.mockito.ArgumentMatchers.any(),
                        org.mockito.ArgumentMatchers.any());
    }

    private static CurrentUser user() {
        return new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
    }
}
