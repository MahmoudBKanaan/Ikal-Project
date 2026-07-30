package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.dto.CustomerComplaintSummary;
import com.ikal.ops.complaint.repository.CustomerComplaintReadRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerComplaintListService implements CustomerComplaintListService {
    private final CustomerRepository customerRepository;
    private final CustomerComplaintReadRepository complaintRepository;

    public DefaultCustomerComplaintListService(
            CustomerRepository customerRepository,
            CustomerComplaintReadRepository complaintRepository) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.complaintRepository = Objects.requireNonNull(
                complaintRepository, "complaintRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<CustomerComplaintSummary> list(
            PaginationRequest pagination, CurrentUser user) {
        Objects.requireNonNull(pagination, "pagination is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        return complaintRepository.findByCustomerId(customer.getId(), pagination);
    }
}
