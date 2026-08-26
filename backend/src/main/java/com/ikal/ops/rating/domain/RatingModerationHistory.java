package com.ikal.ops.rating.domain;

import com.ikal.ops.customer.domain.RatingStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity @Table(name="rating_moderation_history")
public class RatingModerationHistory {
    @Id @GeneratedValue(strategy=GenerationType.UUID) private UUID id;
    @Column(name="rating_id",nullable=false,updatable=false) private UUID ratingId;
    @Enumerated(EnumType.STRING) @Column(name="from_status",nullable=false,updatable=false) private RatingStatus fromStatus;
    @Enumerated(EnumType.STRING) @Column(name="to_status",nullable=false,updatable=false) private RatingStatus toStatus;
    @Column(name="action",nullable=false,updatable=false,length=20) private String action;
    @Column(name="reason",updatable=false,length=1000) private String reason;
    @Column(name="actor_user_id",nullable=false,updatable=false) private UUID actorUserId;
    @Column(name="changed_at",nullable=false,updatable=false) private Instant changedAt;
    protected RatingModerationHistory() {}
    public RatingModerationHistory(UUID ratingId, RatingStatus from, RatingStatus to, String action, String reason, UUID actor, Instant at) { this.ratingId=Objects.requireNonNull(ratingId);this.fromStatus=Objects.requireNonNull(from);this.toStatus=Objects.requireNonNull(to);this.action=Objects.requireNonNull(action);this.reason=reason;this.actorUserId=Objects.requireNonNull(actor);this.changedAt=Objects.requireNonNull(at); }
    public RatingStatus getFromStatus(){return fromStatus;} public RatingStatus getToStatus(){return toStatus;} public String getAction(){return action;} public String getReason(){return reason;} public UUID getActorUserId(){return actorUserId;} public Instant getChangedAt(){return changedAt;}
}
