package com.ikal.ops.customer.domain;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.validation.DangerousHtmlDetection;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import org.springframework.util.StringUtils;

/** Customer score linked to an order and optionally to one menu item (SKB v3 section 22.4). */
@Entity
@Table(name = "customer_ratings")
public class CustomerRating extends BaseEntity {

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "order_id", nullable = false, updatable = false)
    private UUID orderId;

    @Column(name = "menu_item_id", updatable = false)
    private UUID menuItemId;

    @Column(name = "rating", nullable = false)
    private Integer rating;

    @Column(name = "comment", columnDefinition = "TEXT")
    private String comment;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private RatingStatus status;

    protected CustomerRating() {
    }

    public CustomerRating(
            UUID customerId, UUID orderId, UUID menuItemId, Integer rating, String comment) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        this.orderId = Objects.requireNonNull(orderId, "orderId is required");
        this.menuItemId = menuItemId;
        this.rating = requireRating(rating);
        this.comment = optionalComment(comment);
        this.status = initialStatus(this.comment);
    }

    public void update(Integer rating, String comment) {
        if (status != RatingStatus.PENDING_MODERATION && status != RatingStatus.REJECTED) {
            throw new IllegalStateException("only pending or rejected ratings can be edited");
        }
        Integer updatedRating = requireRating(rating);
        String updatedComment = optionalComment(comment);
        this.rating = updatedRating;
        this.comment = updatedComment;
        applyAutomaticAcceptance();
    }

    public void approve() {
        transitionTo(RatingStatus.APPROVED);
    }

    public void reject() {
        transitionTo(RatingStatus.REJECTED);
    }

    public void hide() {
        transitionTo(RatingStatus.HIDDEN);
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public Integer getRating() {
        return rating;
    }

    public String getComment() {
        return comment;
    }

    public RatingStatus getStatus() {
        return status;
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    private void transitionTo(RatingStatus target) {
        Objects.requireNonNull(target, "target status is required");
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Rating cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    private void applyAutomaticAcceptance() {
        if (comment != null) {
            if (status == RatingStatus.REJECTED) {
                transitionTo(RatingStatus.PENDING_MODERATION);
            }
            return;
        }
        if (status == RatingStatus.REJECTED) {
            transitionTo(RatingStatus.PENDING_MODERATION);
        }
        if (status == RatingStatus.PENDING_MODERATION) {
            transitionTo(RatingStatus.APPROVED);
        }
    }

    private static RatingStatus initialStatus(String comment) {
        return comment == null ? RatingStatus.APPROVED : RatingStatus.PENDING_MODERATION;
    }

    private static Integer requireRating(Integer value) {
        Objects.requireNonNull(value, "rating is required");
        if (value < 1 || value > 5) {
            throw new IllegalArgumentException("rating must be between 1 and 5");
        }
        return value;
    }

    private static String optionalComment(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.length() > 4000
                || normalized.chars().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(normalized)) {
            throw new IllegalArgumentException("comment is invalid");
        }
        return normalized;
    }
}
