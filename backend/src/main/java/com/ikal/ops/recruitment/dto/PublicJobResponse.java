package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.JobType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Localized projection of a published job; tenant and management fields are omitted. */
public record PublicJobResponse(
    UUID id,
    String title,
    String description,
    String requirements,
    JobType jobType,
    Instant publishedAt,
    Instant applicationsOpenAt,
    Instant applicationsCloseAt,
    List<PublicJobQuestionResponse> questions) {
  public PublicJobResponse {
    questions = questions == null ? List.of() : List.copyOf(questions);
  }

  public PublicJobResponse(
      UUID id,
      String title,
      String description,
      String requirements,
      JobType jobType,
      Instant publishedAt) {
    this(id, title, description, requirements, jobType, publishedAt, null, null, List.of());
  }
}
