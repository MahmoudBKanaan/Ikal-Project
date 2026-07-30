package com.ikal.ops.complaint.dto;

import com.ikal.ops.common.validation.CodePointLength;
import com.ikal.ops.common.validation.NoControlCharacters;
import jakarta.validation.constraints.NotBlank;

public record CreateComplaintReplyRequest(
        @NotBlank @NoControlCharacters @CodePointLength(max = 4000) String body,
        boolean customerVisible) {
    public CreateComplaintReplyCommand toCommand() {
        return new CreateComplaintReplyCommand(body, customerVisible);
    }
}
