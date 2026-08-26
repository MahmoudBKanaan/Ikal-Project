package com.ikal.ops.content.domain;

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

/** Tenant-scoped message submitted through an Ikal public contact form. */
@Entity
@Table(name = "contact_messages")
public class ContactMessage extends IkalScopedEntity {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Z0-9-]+(?:\\.[A-Z0-9-]+)+$",
            Pattern.CASE_INSENSITIVE);

    @Column(name = "sender_name", nullable = false, updatable = false, length = 255)
    private String senderName;

    @Column(name = "sender_email", updatable = false, length = 255)
    private String senderEmail;

    @Column(name = "sender_phone", updatable = false, length = 50)
    private String senderPhone;

    @Column(name = "subject", updatable = false, length = 255)
    private String subject;

    @Column(name = "message_body", nullable = false, updatable = false, columnDefinition = "TEXT")
    private String messageBody;

    @Column(name = "source_page", updatable = false, length = 500)
    private String sourcePage;

    @Column(name = "source_app", updatable = false, length = 100)
    private String sourceApp;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private ContactMessageStatus status;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private Instant submittedAt;

    @Column(name = "resolved_by") private UUID resolvedBy;
    @Column(name = "resolved_at") private Instant resolvedAt;
    @Column(name = "resolution_note", length = 1000) private String resolutionNote;

    protected ContactMessage() {
    }

    public ContactMessage(UUID ikalCompanyId, String senderName, String senderEmail,
            String senderPhone, String subject, String messageBody, Instant submittedAt) {
        this(ikalCompanyId, senderName, senderEmail, senderPhone, subject, messageBody,
                null, null, submittedAt);
    }

    public ContactMessage(UUID ikalCompanyId, String senderName, String senderEmail,
            String senderPhone, String subject, String messageBody, String sourcePage,
            String sourceApp, Instant submittedAt) {
        super(ikalCompanyId);
        this.senderName = requirePlainText(senderName, "senderName", 255);
        this.senderEmail = optionalEmail(senderEmail);
        this.senderPhone = optionalPhone(senderPhone);
        this.subject = optionalUserText(subject, "subject", 255);
        this.messageBody = requireUserText(messageBody, "messageBody", 5000);
        this.sourcePage = optionalPlainText(sourcePage, "sourcePage", 500);
        this.sourceApp = optionalPlainText(sourceApp, "sourceApp", 100);
        this.status = ContactMessageStatus.NEW;
        this.submittedAt = Objects.requireNonNull(submittedAt, "submittedAt is required");
    }

    @JsonIgnore
    public String getSenderName() {
        return senderName;
    }

    @JsonIgnore
    public String getSenderEmail() {
        return senderEmail;
    }

    @JsonIgnore
    public String getSenderPhone() {
        return senderPhone;
    }

    public String getSubject() {
        return subject;
    }

    @JsonIgnore
    public String getMessageBody() {
        return messageBody;
    }

    public String getSourcePage() {
        return sourcePage;
    }

    public String getSourceApp() {
        return sourceApp;
    }

    /** @deprecated use {@link #getMessageBody()}. */
    @Deprecated(forRemoval = false)
    @JsonIgnore
    public String getMessage() {
        return messageBody;
    }

    public ContactMessageStatus getStatus() {
        return status;
    }

    public void markInReview() {
        transitionTo(ContactMessageStatus.IN_REVIEW);
    }

    public void resolve(UUID actorUserId, Instant at, String note) {
        String validatedNote = requirePlainText(note, "resolutionNote", 1000);
        transitionTo(ContactMessageStatus.RESOLVED);
        resolvedBy = Objects.requireNonNull(actorUserId, "actorUserId is required");
        resolvedAt = Objects.requireNonNull(at, "resolvedAt is required");
        resolutionNote = validatedNote;
    }

    public void markSpam() {
        transitionTo(ContactMessageStatus.SPAM);
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public UUID getResolvedBy() { return resolvedBy; }
    public Instant getResolvedAt() { return resolvedAt; }
    public String getResolutionNote() { return resolutionNote; }

    private void transitionTo(ContactMessageStatus target) {
        ContactMessageStatus next = Objects.requireNonNull(target, "target status is required");
        if (status == next) {
            return;
        }
        Set<ContactMessageStatus> allowed = switch (status) {
            case NEW -> Set.of(ContactMessageStatus.IN_REVIEW, ContactMessageStatus.RESOLVED,
                    ContactMessageStatus.SPAM);
            case IN_REVIEW -> Set.of(ContactMessageStatus.RESOLVED, ContactMessageStatus.SPAM);
            case RESOLVED, SPAM -> Set.of();
        };
        if (!allowed.contains(next)) {
            throw new IllegalStateException(
                    "contact message cannot transition from " + status + " to " + next);
        }
        status = next;
    }

    private static String optionalEmail(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = validatePlainText(value.trim(), "senderEmail", 255)
                .toLowerCase(Locale.ROOT);
        if (!EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new IllegalArgumentException("senderEmail is invalid");
        }
        return normalized;
    }

    private static String requirePlainText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        rejectUnsafeRawText(value, field, false);
        return validatePlainText(value.trim(), field, maximumLength);
    }

    private static String requireUserText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field + " is required");
        }
        rejectUnsafeRawText(value, field, true);
        return validatePlainText(value, field, maximumLength);
    }

    private static String optionalUserText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        rejectUnsafeRawText(value, field, false);
        return validatePlainText(value, field, maximumLength);
    }

    private static String optionalPlainText(String value, String field, int maximumLength) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        rejectUnsafeRawText(value, field, false);
        return validatePlainText(value.trim(), field, maximumLength);
    }

    private static String optionalPhone(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = validatePlainText(value.trim(), "senderPhone", 50);
        int digits = 0;
        for (int index = 0; index < normalized.length(); ) {
            int codePoint = normalized.codePointAt(index);
            index += Character.charCount(codePoint);
            if (isSupportedPhoneDigit(codePoint)) {
                digits++;
            } else if (codePoint != '+' && codePoint != '-' && codePoint != ' '
                    && codePoint != '.' && codePoint != '(' && codePoint != ')') {
                throw new IllegalArgumentException("senderPhone is invalid");
            }
        }
        if (normalized.indexOf('+') > 0 || normalized.indexOf('+') != normalized.lastIndexOf('+')
                || digits < 7 || digits > 15) {
            throw new IllegalArgumentException("senderPhone is invalid");
        }
        return normalized;
    }

    private static boolean isSupportedPhoneDigit(int codePoint) {
        return (codePoint >= '0' && codePoint <= '9')
                || (codePoint >= 0x0660 && codePoint <= 0x0669)
                || (codePoint >= 0x06F0 && codePoint <= 0x06F9);
    }

    private static String validatePlainText(String value, String field, int maximumLength) {
        if (value.codePointCount(0, value.length()) > maximumLength
                || containsForbiddenControl(value, "messageBody".equals(field))
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return value;
    }

    private static void rejectUnsafeRawText(
            String value, String field, boolean allowTextFormatting) {
        if (containsForbiddenControl(value, allowTextFormatting)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
    }

    private static boolean containsForbiddenControl(String value, boolean allowTextFormatting) {
        return value.codePoints().anyMatch(codePoint -> Character.isISOControl(codePoint)
                && (!allowTextFormatting
                        || (codePoint != '\n' && codePoint != '\r' && codePoint != '\t')));
    }
}
