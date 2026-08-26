package com.ikal.ops.hr.domain;

import com.ikal.ops.common.domain.IkalScopedEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "hr_request_history")
public class HRRequestHistory extends IkalScopedEntity {
  @Column(name = "hr_request_id", nullable = false, updatable = false) private UUID hrRequestId;
  @Enumerated(EnumType.STRING) @Column(name = "from_status", length = 30, updatable = false) private HRRequestStatus fromStatus;
  @Enumerated(EnumType.STRING) @Column(name = "to_status", nullable = false, length = 30, updatable = false) private HRRequestStatus toStatus;
  @Column(name = "event_type", nullable = false, length = 40, updatable = false) private String eventType;
  @Column(name = "actor_user_id", nullable = false, updatable = false) private UUID actorUserId;
  @Column(name = "reason", nullable = false, length = 2000, updatable = false) private String reason;
  @Column(name = "occurred_at", nullable = false, updatable = false) private Instant occurredAt;
  protected HRRequestHistory() {}
  public HRRequestHistory(UUID companyId, UUID requestId, HRRequestStatus fromStatus, HRRequestStatus toStatus,
      String eventType, UUID actorUserId, String reason, Instant occurredAt) {
    super(companyId); this.hrRequestId=Objects.requireNonNull(requestId); this.fromStatus=fromStatus;
    this.toStatus=Objects.requireNonNull(toStatus); this.eventType=text(eventType,40); this.actorUserId=Objects.requireNonNull(actorUserId);
    this.reason=text(reason,2000); this.occurredAt=Objects.requireNonNull(occurredAt);
  }
  private static String text(String value,int max){if(value==null||value.isBlank()||value.length()>max||DangerousHtmlDetection.containsDangerousHtml(value))throw new IllegalArgumentException("history text is invalid");return value.trim();}
  public UUID getHrRequestId(){return hrRequestId;} public HRRequestStatus getFromStatus(){return fromStatus;} public HRRequestStatus getToStatus(){return toStatus;}
  public String getEventType(){return eventType;} public UUID getActorUserId(){return actorUserId;} public String getReason(){return reason;} public Instant getOccurredAt(){return occurredAt;}
}
