package com.ikal.ops.recruitment.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.net.URI;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "recruitment_interviews")
public class Interview extends IkalScopedEntity {
    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;
    @Column(name = "scheduled_at", nullable = false)
    private Instant scheduledAt;
    @Column(name = "location", length = 500)
    private String location;
    @Column(name = "meeting_url", length = 1000)
    private String meetingUrl;
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    private InterviewStatus status;
    @Column(name = "notes", length = 4000)
    private String notes;

    protected Interview() { }

    public Interview(UUID companyId, UUID applicationId, Instant scheduledAt, String location,
            String meetingUrl, String notes) {
        super(companyId);
        this.applicationId = Objects.requireNonNull(applicationId, "applicationId is required");
        this.status = InterviewStatus.SCHEDULED;
        update(scheduledAt, location, meetingUrl, notes, InterviewStatus.SCHEDULED);
    }

    public void update(Instant scheduledAt, String location, String meetingUrl, String notes,
            InterviewStatus targetStatus) {
        if (status != InterviewStatus.SCHEDULED) {
            throw new IllegalStateException("completed or cancelled interviews are terminal");
        }
        String validLocation = optional(location, "location", 500);
        String validUrl = optionalUrl(meetingUrl);
        if (validLocation == null && validUrl == null) {
            throw new IllegalArgumentException("location or meetingUrl is required");
        }
        InterviewStatus target = Objects.requireNonNull(targetStatus, "status is required");
        this.scheduledAt = Objects.requireNonNull(scheduledAt, "scheduledAt is required");
        this.location = validLocation;
        this.meetingUrl = validUrl;
        this.notes = optional(notes, "notes", 4000);
        this.status = target;
    }

    public UUID getApplicationId() { return applicationId; }
    public Instant getScheduledAt() { return scheduledAt; }
    public String getLocation() { return location; }
    public String getMeetingUrl() { return meetingUrl; }
    public InterviewStatus getStatus() { return status; }
    public String getNotes() { return notes; }

    private static String optionalUrl(String value) {
        String normalized = optional(value, "meetingUrl", 1000);
        if (normalized == null) return null;
        URI uri;
        try { uri = URI.create(normalized); }
        catch (IllegalArgumentException exception) { throw new IllegalArgumentException("meetingUrl is invalid"); }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            throw new IllegalArgumentException("meetingUrl must be an absolute HTTPS URL");
        }
        return normalized;
    }

    private static String optional(String value, String field, int max) {
        if (!StringUtils.hasText(value)) return null;
        String normalized = value.trim();
        if (normalized.codePointCount(0, normalized.length()) > max
                || normalized.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException(field + " is invalid");
        }
        return normalized;
    }
}
