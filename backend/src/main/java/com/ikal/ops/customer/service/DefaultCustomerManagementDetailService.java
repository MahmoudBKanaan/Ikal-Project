package com.ikal.ops.customer.service;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.ManagementCustomerSummary;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.policy.CustomerManagementPermissionPolicy;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerManagementDetailService
        implements CustomerManagementDetailService {
    private final CustomerRepository customerRepository;
    private final CustomerManagementPermissionPolicy permissionPolicy;
    private final AuditService auditService;

    public DefaultCustomerManagementDetailService(
            CustomerRepository customerRepository,
            CustomerManagementPermissionPolicy permissionPolicy,
            AuditService auditService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.permissionPolicy = Objects.requireNonNull(
                permissionPolicy, "permissionPolicy is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
    }

    @Override
    @Transactional(readOnly = true)
    public ManagementCustomerSummary get(UUID customerId, CurrentUser user) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(user, "user is required");
        permissionPolicy.requireRead(user);
        Customer customer = customerRepository.findByIdAndDeletedAtIsNull(customerId)
                .filter(candidate -> candidate.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        boolean includeSensitive = permissionPolicy.canReadSensitive(user);
        if (includeSensitive && customer.getId() != null) {
            auditService.recordCustomerSensitiveDataRead(
                    user.ikalCompanyId(), user.userId(), customer.getId());
        }
        return ManagementCustomerSummary.from(customer, includeSensitive);
    }
}
