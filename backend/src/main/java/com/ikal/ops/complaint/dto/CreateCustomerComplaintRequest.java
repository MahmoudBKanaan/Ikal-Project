package com.ikal.ops.complaint.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import com.ikal.ops.complaint.domain.ComplaintCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateCustomerComplaintRequest(
        @NotNull UUID brandId,
        UUID orderId,
        @NotNull ComplaintCategory category,
        @NotBlank @NoControlCharacters @CodePointLength(max = 255) String subject,
        @NotBlank @NoControlCharacters @CodePointLength(max = 4000) String description) {

    public CreateCustomerComplaintCommand toCommand() {
        return new CreateCustomerComplaintCommand(
                brandId, orderId, category, subject, description);
    }
}
