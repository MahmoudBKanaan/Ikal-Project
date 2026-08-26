package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.PrivacyRequestType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateCustomerPrivacyRequestRequest(
        @NotNull PrivacyRequestType requestType,
        @Size(max = 2000) String notes) {
}
