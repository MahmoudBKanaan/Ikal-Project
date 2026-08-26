package com.ikal.ops.recruitment.dto;

import com.ikal.ops.recruitment.domain.JobQuestionResponseType;
import java.util.List;
import java.util.UUID;

public record PublicJobQuestionResponse(
    UUID id,
    String prompt,
    JobQuestionResponseType responseType,
    boolean required,
    List<String> options,
    int sortOrder) {}
