package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.CommentStatus;
import com.ikal.ops.customer.dto.PublicCustomerCommentResponse;
import com.ikal.ops.customer.repository.CustomerCommentRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Ensures pending, rejected, hidden, or deleted customer comments never reach public display. */
@Service
public class DefaultPublicCustomerCommentQueryService
        implements PublicCustomerCommentQueryService {
    private final CustomerCommentRepository commentRepository;

    public DefaultPublicCustomerCommentQueryService(
            CustomerCommentRepository commentRepository) {
        this.commentRepository = Objects.requireNonNull(
                commentRepository, "commentRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublicCustomerCommentResponse> listApprovedForMenuItem(UUID menuItemId) {
        UUID requiredMenuItemId = Objects.requireNonNull(menuItemId, "menuItemId is required");
        return commentRepository.findByMenuItemIdAndStatusAndDeletedAtIsNull(
                        requiredMenuItemId, CommentStatus.APPROVED).stream()
                .filter(comment -> comment.getStatus() == CommentStatus.APPROVED)
                .map(comment -> new PublicCustomerCommentResponse(comment.getBody()))
                .toList();
    }
}
