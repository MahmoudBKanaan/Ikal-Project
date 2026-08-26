package com.ikal.ops.recruitment.domain;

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

@Entity
@Table(name = "job_questions")
public class JobQuestion extends IkalScopedEntity {
    @Column(name = "job_post_id", nullable = false, updatable = false)
    private UUID jobPostId;
    @Column(name = "prompt_en", nullable = false, length = 1000)
    private String promptEn;
    @Column(name = "prompt_ar", nullable = false, length = 1000)
    private String promptAr;
    @Enumerated(EnumType.STRING)
    @Column(name = "response_type", nullable = false, length = 30)
    private JobQuestionResponseType responseType;
    @Column(name = "required", nullable = false)
    private boolean required;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "options_json", nullable = false, columnDefinition = "jsonb")
    private List<String> options;
    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    protected JobQuestion() { }

    public JobQuestion(UUID companyId, UUID jobPostId, String promptEn, String promptAr,
            JobQuestionResponseType responseType, boolean required, List<String> options,
            int sortOrder) {
        super(companyId);
        this.jobPostId = Objects.requireNonNull(jobPostId, "jobPostId is required");
        update(promptEn, promptAr, responseType, required, options);
        changeSortOrder(sortOrder);
    }

    public void update(String promptEn, String promptAr, JobQuestionResponseType responseType,
            boolean required, List<String> options) {
        this.promptEn = text(promptEn, "promptEn", 1000);
        this.promptAr = text(promptAr, "promptAr", 1000);
        this.responseType = Objects.requireNonNull(responseType, "responseType is required");
        List<String> normalized = options == null ? List.of() : options.stream()
                .map(option -> text(option, "option", 255)).distinct().toList();
        if ((responseType == JobQuestionResponseType.SINGLE_CHOICE
                || responseType == JobQuestionResponseType.MULTIPLE_CHOICE)
                && normalized.size() < 2) {
            throw new IllegalArgumentException("choice questions require at least two options");
        }
        if (responseType != JobQuestionResponseType.SINGLE_CHOICE
                && responseType != JobQuestionResponseType.MULTIPLE_CHOICE
                && !normalized.isEmpty()) {
            throw new IllegalArgumentException("options are only allowed for choice questions");
        }
        this.required = required;
        this.options = List.copyOf(normalized);
    }

    public void changeSortOrder(int value) {
        if (value < 0) throw new IllegalArgumentException("sortOrder must be non-negative");
        sortOrder = value;
    }

    public UUID getJobPostId() { return jobPostId; }
    public String getPromptEn() { return promptEn; }
    public String getPromptAr() { return promptAr; }
    public JobQuestionResponseType getResponseType() { return responseType; }
    public boolean isRequired() { return required; }
    public List<String> getOptions() { return options; }
    public int getSortOrder() { return sortOrder; }

    private static String text(String value, String field, int max) {
        if (!StringUtils.hasText(value)) throw new IllegalArgumentException(field + " is required");
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > max
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
