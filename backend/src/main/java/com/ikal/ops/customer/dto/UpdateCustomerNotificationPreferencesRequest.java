package com.ikal.ops.customer.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record UpdateCustomerNotificationPreferencesRequest(
        @NotNull Boolean notificationsEnabled,
        @NotBlank @Pattern(regexp = "^(ar|en)$") String preferredLocale) {
}
