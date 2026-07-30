package com.ikal.ops.complaint.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;

public record CloseComplaintRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 1000) String reason) {
    public CloseComplaintCommand toCommand() {
        return new CloseComplaintCommand(reason);
    }
}
