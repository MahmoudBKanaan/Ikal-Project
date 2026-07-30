package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.dto.UpdateCustomerProfileRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerProfileService implements CustomerProfileService {
    private final CustomerRepository customerRepository;

    public DefaultCustomerProfileService(CustomerRepository customerRepository) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public CustomerProfileResponse get(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        return toResponse(customer);
    }

    @Override
    @Transactional
    public CustomerProfileResponse update(UpdateCustomerProfileRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findForUpdateByAppUserId(user.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        customer.updateProfile(request.fullName(), request.phone(), request.email());
        customer.markUpdated(user.userId());
        return toResponse(customerRepository.save(customer));
    }

    private static CustomerProfileResponse toResponse(Customer customer) {
        return new CustomerProfileResponse(
                customer.getId(), customer.getFullName(), customer.getPhone(), customer.getEmail(),
                customer.getStatus(), customer.getCreatedAt());
    }
}
