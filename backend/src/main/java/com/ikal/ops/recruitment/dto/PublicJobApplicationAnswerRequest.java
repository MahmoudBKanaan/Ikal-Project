package com.ikal.ops.recruitment.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

/** Answer to a server-owned question in the published application schema. */
public record PublicJobApplicationAnswerRequest(
        @NotNull UUID questionId,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotNull @Size(min = 1, max = 20)
        List<@NotBlank @Size(max = 4000) String> values) {

    @Override
    public String toString() {
        return "PublicJobApplicationAnswerRequest[questionId=" + questionId
                + ", values=[REDACTED]]";
    }
}
