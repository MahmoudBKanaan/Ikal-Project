package com.ikal.ops.recruitment.domain;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.util.StringUtils;

/** Applicant-PII recruitment aggregate defined by SKB v3 section 24.2. */
@Entity
@Table(name = "job_applications")
public class JobApplication extends IkalScopedEntity {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9-]+(?:\\.[A-Z0-9-]+)+$",
            Pattern.CASE_INSENSITIVE);

    @Column(name = "job_post_id", nullable = false, updatable = false)
    private UUID jobPostId;

    @Column(name = "applicant_name", nullable = false, updatable = false, length = 255)
    private String applicantName;

    @Column(name = "applicant_email", nullable = false, updatable = false, length = 255)
    private String applicantEmail;

    @Column(name = "applicant_phone", nullable = false, updatable = false, length = 50)
    private String applicantPhone;

    @Column(name = "cv_file_id", updatable = false)
    private UUID cvFileId;

    @Column(name = "cover_letter", updatable = false, columnDefinition = "TEXT")
    private String coverLetter;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private JobApplicationStatus status;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    protected JobApplication() {
    }

    public JobApplication(UUID ikalCompanyId, UUID jobPostId, String applicantName,
            String applicantEmail, String applicantPhone, UUID cvFileId,
            String coverLetter, Instant submittedAt) {
        super(ikalCompanyId);
        this.jobPostId = Objects.requireNonNull(jobPostId, "jobPostId is required");
        this.applicantName = requirePlainText(applicantName, "applicantName", 255);
        this.applicantEmail = requireEmail(applicantEmail);
        this.applicantPhone = requirePhone(applicantPhone);
        this.cvFileId = cvFileId;
        this.coverLetter = optionalPlainText(coverLetter, "coverLetter", 5000);
        this.status = JobApplicationStatus.SUBMITTED;
        this.submittedAt = Objects.requireNonNull(submittedAt, "submittedAt is required");
    }

    public void changeStatus(JobApplicationStatus target) {
        JobApplicationStatus next = Objects.requireNonNull(target, "target status is required");
        if (status == next) {
            return;
        }
        if (!allowedTargets(status).contains(next)) {
            throw new IllegalStateException(
                    "job application cannot transition from " + status + " to " + next);
        }
        status = next;
    }

    public UUID getJobPostId() { return jobPostId; }
    @JsonIgnore public String getApplicantName() { return applicantName; }
    @JsonIgnore public String getApplicantEmail() { return applicantEmail; }
    @JsonIgnore public String getApplicantPhone() { return applicantPhone; }
    @JsonIgnore public UUID getCvFileId() { return cvFileId; }
    @JsonIgnore public String getCoverLetter() { return coverLetter; }
    public JobApplicationStatus getStatus() { return status; }
    public Instant getSubmittedAt() { return submittedAt; }

    private static Set<JobApplicationStatus> allowedTargets(JobApplicationStatus current) {
        return switch (current) {
            case SUBMITTED -> Set.of(JobApplicationStatus.UNDER_REVIEW,
                    JobApplicationStatus.WITHDRAWN);
            case UNDER_REVIEW -> Set.of(JobApplicationStatus.SHORTLISTED,
                    JobApplicationStatus.REJECTED, JobApplicationStatus.WITHDRAWN);
            case SHORTLISTED -> Set.of(JobApplicationStatus.INTERVIEW,
                    JobApplicationStatus.REJECTED, JobApplicationStatus.WITHDRAWN);
            case INTERVIEW -> Set.of(JobApplicationStatus.ACCEPTED,
                    JobApplicationStatus.REJECTED, JobApplicationStatus.WITHDRAWN);
            case ACCEPTED, REJECTED, WITHDRAWN -> Set.of();
        };
    }

    private static String requireEmail(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("applicantEmail is required");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 255
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)
                || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("applicantEmail is invalid");
        }
        return normalized;
    }

    private static String requirePlainText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        return validatePlainText(value.trim(), field, maximumLength);
    }

    private static String requirePhone(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("applicantPhone is required");
        }
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > 50
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("applicantPhone is invalid");
        }
        int digits = 0;
        for (int index = 0; index < normalized.length(); ) {
            int codePoint = normalized.codePointAt(index);
            index += Character.charCount(codePoint);
            if (isSupportedPhoneDigit(codePoint)) {
                digits++;
            } else if (codePoint != '+' && codePoint != '-' && codePoint != ' '
                    && codePoint != '.' && codePoint != '(' && codePoint != ')') {
                throw new IllegalArgumentException("applicantPhone is invalid");
            }
        }
        if (normalized.indexOf('+') > 0 || normalized.indexOf('+') != normalized.lastIndexOf('+')
                || digits < 7 || digits > 15) {
            throw new IllegalArgumentException("applicantPhone is invalid");
        }
        return normalized;
    }

    private static boolean isSupportedPhoneDigit(int codePoint) {
        return (codePoint >= '0' && codePoint <= '9')
                || (codePoint >= 0x0660 && codePoint <= 0x0669)
                || (codePoint >= 0x06F0 && codePoint <= 0x06F9);
    }

    private static String optionalPlainText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        if (value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return validatePlainText(value, field, maximumLength);
    }

    private static String validatePlainText(String value, String field, int maximumLength) {
        if (value.codePointCount(0, value.length()) > maximumLength
                || value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }
}
