package com.ikal.ops.recruitment.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

@Entity
@Table(name = "applicant_communications")
public class ApplicantCommunication extends IkalScopedEntity {
    @Column(name = "application_id", nullable = false, updatable = false)
    private UUID applicationId;
    @Enumerated(EnumType.STRING) @Column(name = "channel", nullable = false, updatable = false, length = 20)
    private ApplicantCommunicationChannel channel;
    @Column(name = "subject_en", nullable = false, updatable = false, length = 255) private String subjectEn;
    @Column(name = "subject_ar", nullable = false, updatable = false, length = 255) private String subjectAr;
    @Column(name = "body_en", nullable = false, updatable = false, length = 4000) private String bodyEn;
    @Column(name = "body_ar", nullable = false, updatable = false, length = 4000) private String bodyAr;
    @Enumerated(EnumType.STRING) @Column(name = "status", nullable = false, length = 20)
    private ApplicantCommunicationStatus status;
    @Column(name = "queued_at", nullable = false, updatable = false) private Instant queuedAt;

    protected ApplicantCommunication() { }
    public ApplicantCommunication(UUID companyId, UUID applicationId,
            ApplicantCommunicationChannel channel, String subjectEn, String subjectAr,
            String bodyEn, String bodyAr, Instant queuedAt) {
        super(companyId);
        this.applicationId = Objects.requireNonNull(applicationId);
        this.channel = Objects.requireNonNull(channel);
        this.subjectEn = text(subjectEn, "subjectEn", 255);
        this.subjectAr = text(subjectAr, "subjectAr", 255);
        this.bodyEn = text(bodyEn, "bodyEn", 4000);
        this.bodyAr = text(bodyAr, "bodyAr", 4000);
        this.status = ApplicantCommunicationStatus.QUEUED;
        this.queuedAt = Objects.requireNonNull(queuedAt);
    }
    public UUID getApplicationId() { return applicationId; }
    public ApplicantCommunicationChannel getChannel() { return channel; }
    public String getSubjectEn() { return subjectEn; }
    public String getSubjectAr() { return subjectAr; }
    public String getBodyEn() { return bodyEn; }
    public String getBodyAr() { return bodyAr; }
    public ApplicantCommunicationStatus getStatus() { return status; }
    public Instant getQueuedAt() { return queuedAt; }
    private static String text(String value,String field,int max){if(!StringUtils.hasText(value))throw new IllegalArgumentException(field+" is required");String n=value.trim();if(n.length()>max||n.codePoints().anyMatch(Character::isISOControl)||DangerousHtmlDetection.containsDangerousHtml(n))throw new IllegalArgumentException(field+" is invalid");return n;}
}
