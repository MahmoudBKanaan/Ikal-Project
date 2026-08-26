package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.service.CustomerEmailMasker;
import com.ikal.ops.customer.service.CustomerPhoneMasker;
import java.time.Instant;
import java.util.UUID;

/** Privacy-minimal projection used only by the paginated management directory. */
public record CustomerSummary(
    UUID id,
    String fullName,
    String maskedPhone,
    String maskedEmail,
    CustomerStatus status,
    Instant createdAt) {

  public static CustomerSummary from(Customer customer) {
    return new CustomerSummary(
        customer.getId(),
        customer.getFullName(),
        CustomerPhoneMasker.mask(customer.getPhone()),
        CustomerEmailMasker.mask(customer.getEmail()),
        customer.getStatus(),
        customer.getCreatedAt());
  }
}
