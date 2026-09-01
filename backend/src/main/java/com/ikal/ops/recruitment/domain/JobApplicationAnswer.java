package com.ikal.ops.recruitment.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.util.StringUtils;

/** Immutable answer and question snapshot captured with a submitted application. */
@Entity
@Table(name = "job_application_answers")
public class JobApplicationAnswer extends IkalScopedEntity {
    @Column(name = "job_application_id", nullable = false, updatable = false)
    private UUID jobApplicationId;

    @Column(name = "job_question_id", nullable = false, updatable = false)
    private UUID jobQuestionId;

    @Column(name = "prompt_en_snapshot", nullable = false, updatable = false, length = 1000)
    private String promptEnSnapshot;

    @Column(name = "prompt_ar_snapshot", nullable = false, updatable = false, length = 1000)
    private String promptArSnapshot;

    @Enumerated(EnumType.STRING)
    @Column(name = "response_type_snapshot", nullable = false, updatable = false, length = 30)
    private JobQuestionResponseType responseTypeSnapshot;

    @JsonIgnore
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "answer_values_json", nullable = false, updatable = false, columnDefinition = "jsonb")
    private List<String> answerValues;

    @Column(name = "sort_order", nullable = false, updatable = false)
    private int sortOrder;

    protected JobApplicationAnswer() {
    }

    public JobApplicationAnswer(UUID companyId, UUID jobApplicationId, JobQuestion question,
            List<String> answerValues) {
        super(companyId);
        this.jobApplicationId = Objects.requireNonNull(jobApplicationId,
                "jobApplicationId is required");
        JobQuestion source = Objects.requireNonNull(question, "question is required");
        this.jobQuestionId = Objects.requireNonNull(source.getId(), "question id is required");
        this.promptEnSnapshot = source.getPromptEn();
        this.promptArSnapshot = source.getPromptAr();
        this.responseTypeSnapshot = source.getResponseType();
        this.sortOrder = source.getSortOrder();
        if (answerValues == null || answerValues.isEmpty()) {
            throw new IllegalArgumentException("answerValues are required");
        }
        this.answerValues = answerValues.stream()
                .map(JobApplicationAnswer::plainText)
                .toList();
    }

    public UUID getJobApplicationId() { return jobApplicationId; }
    public UUID getJobQuestionId() { return jobQuestionId; }
    public String getPromptEnSnapshot() { return promptEnSnapshot; }
    public String getPromptArSnapshot() { return promptArSnapshot; }
    public JobQuestionResponseType getResponseTypeSnapshot() { return responseTypeSnapshot; }
    @JsonIgnore public List<String> getAnswerValues() { return answerValues; }
    public int getSortOrder() { return sortOrder; }

    private static String plainText(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("answer value is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 4000
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("answer value is invalid");
        }
        return normalized;
    }
}
