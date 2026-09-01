package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.JobQuestionResponseType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Question staged with a new job post and persisted in the same transaction. */
public record CreateJobQuestionRequest(
    @NotBlank @Size(max = 1000) String promptEn,
    @NotBlank @Size(max = 1000) String promptAr,
    @NotNull JobQuestionResponseType responseType,
    boolean required,
    @Size(max = 50) List<@NotBlank @Size(max = 255) String> options,
    @PositiveOrZero int sortOrder) {

  public CreateJobQuestionRequest {
    options = options == null ? List.of() : List.copyOf(options);
  }
}
