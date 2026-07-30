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

/** Moderated customer comment optionally linked to a menu item or order (SKB v3 section 22.5). */
@Entity
@Table(name = "customer_comments")
public class CustomerComment extends BaseEntity {

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "menu_item_id", updatable = false)
    private UUID menuItemId;

    @Column(name = "order_id", updatable = false)
    private UUID orderId;

    @Column(name = "body", nullable = false, columnDefinition = "TEXT")
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 50)
    private CommentStatus status;

    protected CustomerComment() {
    }

    public CustomerComment(UUID customerId, UUID menuItemId, UUID orderId, String body) {
        this.customerId = Objects.requireNonNull(customerId, "customerId is required");
        if (menuItemId == null && orderId == null) {
            throw new IllegalArgumentException("menuItemId or orderId is required");
        }
        this.menuItemId = menuItemId;
        this.orderId = orderId;
        this.body = requireBody(body);
        this.status = CommentStatus.PENDING_MODERATION;
    }

    public void updateBody(String body) {
        if (status != CommentStatus.PENDING_MODERATION && status != CommentStatus.REJECTED) {
            throw new IllegalStateException("only pending or rejected comments can be edited");
        }
        String updatedBody = requireBody(body);
        this.body = updatedBody;
        if (status == CommentStatus.REJECTED) {
            transitionTo(CommentStatus.PENDING_MODERATION);
        }
    }

    public void approve() {
        transitionTo(CommentStatus.APPROVED);
    }

    public void reject() {
        transitionTo(CommentStatus.REJECTED);
    }

    public void hide() {
        transitionTo(CommentStatus.HIDDEN);
    }

    public UUID getCustomerId() {
        return customerId;
    }

    public UUID getMenuItemId() {
        return menuItemId;
    }

    public UUID getOrderId() {
        return orderId;
    }

    public String getBody() {
        return body;
    }

    public CommentStatus getStatus() {
        return status;
    }

    public boolean belongsToCustomer(UUID customerId) {
        return this.customerId.equals(customerId);
    }

    private void transitionTo(CommentStatus target) {
        Objects.requireNonNull(target, "target status is required");
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Comment cannot transition from " + status + " to " + target);
        }
        status = target;
    }

    private static String requireBody(String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("body is required");
        }
        if (value.codePoints().anyMatch(Character::isISOControl)
                || DangerousHtmlDetection.containsDangerousHtml(value)) {
            throw new IllegalArgumentException("body is invalid");
        }
        if (value.codePointCount(0, value.length()) > 4000) {
            throw new IllegalArgumentException("body is invalid");
        }
        return value;
    }
}
