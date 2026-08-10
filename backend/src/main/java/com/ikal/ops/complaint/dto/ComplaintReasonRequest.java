package com.ikal.ops.complaint.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ComplaintReasonRequest(@NotBlank @Size(max = 2000) String reason) {
}
