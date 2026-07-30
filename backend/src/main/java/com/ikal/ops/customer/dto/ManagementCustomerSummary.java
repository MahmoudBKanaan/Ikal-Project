package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.service.CustomerPhoneMasker;
import java.time.Instant;
import java.util.UUID;

public record ManagementCustomerSummary(
        UUID id,
        String fullName,
        String phone,
        String email,
        CustomerStatus status,
        Instant createdAt) {

    public static ManagementCustomerSummary from(Customer customer, boolean includeSensitive) {
        return new ManagementCustomerSummary(
                customer.getId(), customer.getFullName(),
                includeSensitive ? customer.getPhone() : CustomerPhoneMasker.mask(customer.getPhone()),
                customer.getEmail(),
                customer.getStatus(), customer.getCreatedAt());
    }
}
