package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.CustomerStatus;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CustomerExportRequest(
    @Size(max = 200) String query,
    CustomerStatus status,
    String sortBy,
    String sortDirection,
    @NotNull @Min(1) @Max(10000) Integer maximumRows) {}
