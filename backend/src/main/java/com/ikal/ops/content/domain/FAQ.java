package com.ikal.ops.content.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import com.ikal.ops.common.validation.RichTextSanitizer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.util.Objects;
import org.springframework.util.StringUtils;

/** Ordered bilingual frequently asked question (SKB v3 section 23.4). */
@Entity
@Table(name = "faqs")
public class FAQ extends BaseEntity {

    @Column(name = "question_en", nullable = false, length = 1000)
    private String questionEn;

    @Column(name = "question_ar", nullable = false, length = 1000)
    private String questionAr;

    @Column(name = "answer_en", nullable = false, columnDefinition = "TEXT")
    private String answerEn;

    @Column(name = "answer_ar", nullable = false, columnDefinition = "TEXT")
    private String answerAr;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private FAQStatus status;

    protected FAQ() {
    }

    public FAQ(
            String questionEn,
            String questionAr,
            String answerEn,
            String answerAr,
            Integer sortOrder) {
        this.questionEn = requireQuestion(questionEn, "questionEn is required");
        this.questionAr = requireQuestion(questionAr, "questionAr is required");
        this.answerEn = sanitizeAnswer(answerEn, "answerEn is required");
        this.answerAr = sanitizeAnswer(answerAr, "answerAr is required");
        this.sortOrder = requireSortOrder(sortOrder);
        this.status = FAQStatus.ACTIVE;
    }

    public void update(
            String questionEn,
            String questionAr,
            String answerEn,
            String answerAr) {
        String updatedQuestionEn = requireQuestion(questionEn, "questionEn is required");
        String updatedQuestionAr = requireQuestion(questionAr, "questionAr is required");
        String updatedAnswerEn = sanitizeAnswer(answerEn, "answerEn is required");
        String updatedAnswerAr = sanitizeAnswer(answerAr, "answerAr is required");
        this.questionEn = updatedQuestionEn;
        this.questionAr = updatedQuestionAr;
        this.answerEn = updatedAnswerEn;
        this.answerAr = updatedAnswerAr;
    }

    public void changeSortOrder(Integer sortOrder) {
        this.sortOrder = requireSortOrder(sortOrder);
    }

    public void activate() {
        changeStatus(FAQStatus.ACTIVE, null);
    }

    public void deactivate(String reason) {
        changeStatus(FAQStatus.INACTIVE, reason);
    }

    public void changeStatus(FAQStatus target, String reason) {
        Objects.requireNonNull(target, "target status is required");
        if (target == FAQStatus.INACTIVE) {
            requirePlainText(reason, "reason is required", 500);
        }
        if (status == target) {
            return;
        }
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException("FAQ cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    public String getQuestionEn() {
        return questionEn;
    }

    public String getQuestionAr() {
        return questionAr;
    }

    public String getAnswerEn() {
        return answerEn;
    }

    public String getAnswerAr() {
        return answerAr;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public FAQStatus getStatus() {
        return status;
    }

    @PrePersist
    @PreUpdate
    private void sanitizeAnswersForPersistence() {
        answerEn = sanitizeAnswer(answerEn, "answerEn is required");
        answerAr = sanitizeAnswer(answerAr, "answerAr is required");
    }

    private static String requireQuestion(String value, String message) {
        return requirePlainText(value, message, 1000);
    }

    private static String requirePlainText(String value, String message, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        String text = value.trim();
        if (text.length() > maximumLength
                || text.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(text)) {
            throw new IllegalArgumentException(message.replace(" is required", " is invalid"));
        }
        return text;
    }

    private static String sanitizeAnswer(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        String sanitized = RichTextSanitizer.sanitizeCmsHtml(value.trim());
        if (!StringUtils.hasText(sanitized)) {
            throw new IllegalArgumentException(message);
        }
        return sanitized;
    }

    private static Integer requireSortOrder(Integer value) {
        if (value == null) {
            throw new NullPointerException("sortOrder is required");
        }
        if (value < 0) {
            throw new IllegalArgumentException("sortOrder must be non-negative");
        }
        return value;
    }
}
