package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.CommentStatus;
import com.ikal.ops.customer.domain.CustomerComment;
import com.ikal.ops.customer.dto.PublicCustomerCommentResponse;
import com.ikal.ops.customer.repository.CustomerCommentRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPublicCustomerCommentQueryServiceTest {

    @Mock private CustomerCommentRepository comments;

    @Test
    void publicDisplayReturnsOnlyApprovedCommentsEvenIfRepositoryReturnsMixedStatuses() {
        UUID menuItemId = UUID.randomUUID();
        CustomerComment approved = comment(menuItemId, "تعليق معتمد");
        approved.approve();
        CustomerComment pending = comment(menuItemId, "Pending comment");
        CustomerComment rejected = comment(menuItemId, "Rejected comment");
        rejected.reject();
        CustomerComment hidden = comment(menuItemId, "Hidden comment");
        hidden.hide();
        when(comments.findByMenuItemIdAndStatusAndDeletedAtIsNull(
                menuItemId, CommentStatus.APPROVED))
                .thenReturn(List.of(approved, pending, rejected, hidden));

        List<PublicCustomerCommentResponse> result = service().listApprovedForMenuItem(menuItemId);

        assertThat(result).containsExactly(new PublicCustomerCommentResponse("تعليق معتمد"));
        verify(comments).findByMenuItemIdAndStatusAndDeletedAtIsNull(
                menuItemId, CommentStatus.APPROVED);
    }

    @Test
    void publicProjectionContainsBodyOnlyAndCannotExposeCustomerOrInternalTargetIds() {
        assertThat(PublicCustomerCommentResponse.class.getRecordComponents())
                .extracting(component -> component.getName())
                .containsExactly("body")
                .doesNotContain("customerId", "orderId", "menuItemId", "status");
    }

    @Test
    void missingMenuItemIdFailsBeforeRepositoryAccess() {
        assertThatNullPointerException()
                .isThrownBy(() -> service().listApprovedForMenuItem(null))
                .withMessage("menuItemId is required");
    }

    private DefaultPublicCustomerCommentQueryService service() {
        return new DefaultPublicCustomerCommentQueryService(comments);
    }

    private static CustomerComment comment(UUID menuItemId, String body) {
        return new CustomerComment(UUID.randomUUID(), menuItemId, null, body);
    }
}
