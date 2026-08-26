package com.ikal.ops.delivery.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DeliveryFailureRequest(@NotBlank @Size(max = 500) String reason) {}
