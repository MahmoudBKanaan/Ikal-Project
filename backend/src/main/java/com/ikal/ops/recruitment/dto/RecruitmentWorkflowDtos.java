package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class RecruitmentWorkflowDtos {
  private RecruitmentWorkflowDtos() {}

  public record JobQuestionRequest(
      @NotBlank @Size(max = 1000) String promptEn,
      @NotBlank @Size(max = 1000) String promptAr,
      @NotNull JobQuestionResponseType responseType,
      boolean required,
      @Size(max = 50) List<@NotBlank @Size(max = 255) String> options,
      @PositiveOrZero int sortOrder,
      @PositiveOrZero Long version) {
    public JobQuestionRequest(
        String promptEn,
        String promptAr,
        JobQuestionResponseType responseType,
        boolean required,
        List<String> options,
        int sortOrder) {
      this(promptEn, promptAr, responseType, required, options, sortOrder, null);
    }
  }

  public record JobQuestionReorderRequest(@NotEmpty List<@NotNull UUID> questionIds) {}

  public record JobQuestionResponse(
      UUID id,
      UUID jobPostId,
      String promptEn,
      String promptAr,
      JobQuestionResponseType responseType,
      boolean required,
      List<String> options,
      int sortOrder,
      long version) {
    public static JobQuestionResponse from(JobQuestion value) {
      return new JobQuestionResponse(
          value.getId(),
          value.getJobPostId(),
          value.getPromptEn(),
          value.getPromptAr(),
          value.getResponseType(),
          value.isRequired(),
          value.getOptions(),
          value.getSortOrder(),
          value.getVersion() == null ? 0 : value.getVersion());
    }
  }

  public record InterviewRequest(
      @NotNull Instant scheduledAt,
      @Size(max = 500) String location,
      @Size(max = 1000) String meetingUrl,
      @Size(max = 4000) String notes,
      @NotNull InterviewStatus status) {}

  public record InterviewResponse(
      UUID id,
      UUID applicationId,
      Instant scheduledAt,
      String location,
      String meetingUrl,
      InterviewStatus status,
      String notes) {
    public static InterviewResponse from(Interview value) {
      return new InterviewResponse(
          value.getId(),
          value.getApplicationId(),
          value.getScheduledAt(),
          value.getLocation(),
          value.getMeetingUrl(),
          value.getStatus(),
          value.getNotes());
    }
  }

  public record ApplicantCommunicationRequest(
      @NotNull ApplicantCommunicationChannel channel,
      @NotBlank @Size(max = 255) String subjectEn,
      @NotBlank @Size(max = 255) String subjectAr,
      @NotBlank @Size(max = 4000) String bodyEn,
      @NotBlank @Size(max = 4000) String bodyAr) {}

  public record ApplicantCommunicationResponse(
      UUID id,
      UUID applicationId,
      ApplicantCommunicationChannel channel,
      String subjectEn,
      String subjectAr,
      String bodyEn,
      String bodyAr,
      ApplicantCommunicationStatus status,
      Instant queuedAt) {
    public static ApplicantCommunicationResponse from(ApplicantCommunication value) {
      return new ApplicantCommunicationResponse(
          value.getId(),
          value.getApplicationId(),
          value.getChannel(),
          value.getSubjectEn(),
          value.getSubjectAr(),
          value.getBodyEn(),
          value.getBodyAr(),
          value.getStatus(),
          value.getQueuedAt());
    }
  }
}
