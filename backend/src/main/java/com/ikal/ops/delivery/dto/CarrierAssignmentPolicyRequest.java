package com.ikal.ops.delivery.dto;

import com.ikal.ops.delivery.domain.CarrierAssignmentStrategy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

public record CarrierAssignmentPolicyRequest(
        @NotNull UUID outletId,
        boolean autoAssignmentEnabled,
        @NotNull CarrierAssignmentStrategy selectionStrategy,
        boolean whatsappEnabled,
        @NotBlank @Pattern(regexp = "ar|en") String messageLocale,
        Long version) {}
