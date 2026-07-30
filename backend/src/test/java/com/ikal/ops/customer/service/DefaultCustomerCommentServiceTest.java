package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.CommentStatus;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerComment;
import com.ikal.ops.customer.dto.CreateCustomerCommentCommand;
import com.ikal.ops.customer.repository.CustomerCommentRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerCommentServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerCommentRepository commentRepository;
    @Mock private PermissionService permissionService;
    @Mock private Customer customer;

    private DefaultCustomerCommentService service;
    private CurrentUser user;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "customer", Set.of(), Set.of());
        service = new DefaultCustomerCommentService(
                customerRepository, commentRepository, permissionService);
        lenient().when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customer.getId()).thenReturn(customerId);
        lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
    }

    @Test
    void createsPendingArabicCommentForServerResolvedCustomer() {
        UUID menuItemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(commentRepository.save(any(CustomerComment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerComment comment = service.create(new CreateCustomerCommentCommand(
                menuItemId, orderId, "  تجربة رائعة والطعام لذيذ  "), user);

        assertThat(comment.getCustomerId()).isEqualTo(customerId);
        assertThat(comment.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(comment.getOrderId()).isEqualTo(orderId);
        assertThat(comment.getBody()).isEqualTo("  تجربة رائعة والطعام لذيذ  ");
        assertThat(comment.getStatus()).isEqualTo(CommentStatus.PENDING_MODERATION);
        assertThat(comment.getCreatedBy()).isEqualTo(user.userId());
        verify(commentRepository).save(comment);
    }

    @Test
    void supportsEitherMenuItemOrOrderTarget() {
        UUID menuItemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(commentRepository.save(any(CustomerComment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerComment menuComment = service.create(
                new CreateCustomerCommentCommand(menuItemId, null, "Menu comment"), user);
        CustomerComment orderComment = service.create(
                new CreateCustomerCommentCommand(null, orderId, "Order comment"), user);

        assertThat(menuComment.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(menuComment.getOrderId()).isNull();
        assertThat(orderComment.getMenuItemId()).isNull();
        assertThat(orderComment.getOrderId()).isEqualTo(orderId);
    }

    @Test
    void rejectsMissingTargetOrUnsafeBodyWithoutSaving() {
        assertThatThrownBy(() -> service.create(
                        new CreateCustomerCommentCommand(null, null, "Comment"), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("menuItemId or orderId is required");
        assertThatThrownBy(() -> service.create(new CreateCustomerCommentCommand(
                        UUID.randomUUID(), null, "<script>x</script>"), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("body is invalid");
        verify(commentRepository, never()).save(any());
    }

    @Test
    void rejectsIdentityWithoutCustomerProfileBeforeCreatingComment() {
        when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new CreateCustomerCommentCommand(
                        UUID.randomUUID(), null, "Comment"), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void moderatorCanApproveRejectAndHideUsingControlledStatuses() {
        CurrentUser moderator = new CurrentUser(
                UUID.randomUUID(), user.ikalCompanyId(), "moderator",
                Set.of("customer.manage"), Set.of());
        CustomerComment approved = comment();
        CustomerComment rejected = comment();
        CustomerComment hidden = comment();
        UUID approvedId = UUID.randomUUID();
        UUID rejectedId = UUID.randomUUID();
        UUID hiddenId = UUID.randomUUID();
        when(commentRepository.findByIdAndDeletedAtIsNull(approvedId))
                .thenReturn(Optional.of(approved));
        when(commentRepository.findByIdAndDeletedAtIsNull(rejectedId))
                .thenReturn(Optional.of(rejected));
        when(commentRepository.findByIdAndDeletedAtIsNull(hiddenId))
                .thenReturn(Optional.of(hidden));
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));
        when(commentRepository.save(any(CustomerComment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        assertThat(service.approve(approvedId, moderator).getStatus())
                .isEqualTo(CommentStatus.APPROVED);
        assertThat(service.reject(rejectedId, moderator).getStatus())
                .isEqualTo(CommentStatus.REJECTED);
        assertThat(service.hide(hiddenId, moderator).getStatus())
                .isEqualTo(CommentStatus.HIDDEN);
        assertThat(approved.getUpdatedBy()).isEqualTo(moderator.userId());
        verify(permissionService, org.mockito.Mockito.times(3)).require(
                moderator, "customer.manage",
                RequiredScope.ikalCompany(moderator.ikalCompanyId()));
    }

    @Test
    void invalidModerationTransitionDoesNotSave() {
        CurrentUser moderator = new CurrentUser(
                UUID.randomUUID(), user.ikalCompanyId(), "moderator",
                Set.of("customer.manage"), Set.of());
        UUID commentId = UUID.randomUUID();
        CustomerComment comment = comment();
        comment.approve();
        when(commentRepository.findByIdAndDeletedAtIsNull(commentId))
                .thenReturn(Optional.of(comment));
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> service.reject(commentId, moderator))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Comment cannot transition from APPROVED to REJECTED");
        verify(commentRepository, never()).save(any());
    }

    @Test
    void crossCompanyCommentIsHiddenFromModerator() {
        CurrentUser moderator = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "moderator",
                Set.of("customer.manage"), Set.of());
        UUID commentId = UUID.randomUUID();
        CustomerComment comment = comment();
        when(commentRepository.findByIdAndDeletedAtIsNull(commentId))
                .thenReturn(Optional.of(comment));
        when(customerRepository.findByIdAndDeletedAtIsNull(customerId))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> service.approve(commentId, moderator))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(commentRepository, never()).save(any());
    }

    @Test
    void permissionDeniedModeratorCannotDiscoverOrMutateComment() {
        CurrentUser deniedModerator = new CurrentUser(
                UUID.randomUUID(), user.ikalCompanyId(), "denied-moderator",
                Set.of(), Set.of());
        UUID commentId = UUID.randomUUID();
        RequiredScope companyScope = RequiredScope.ikalCompany(
                deniedModerator.ikalCompanyId());
        doThrow(new AccessDeniedException("Missing permission: customer.manage"))
                .when(permissionService)
                .require(deniedModerator, "customer.manage", companyScope);

        assertThatThrownBy(() -> service.approve(commentId, deniedModerator))
                .isInstanceOf(AccessDeniedException.class)
                .hasMessage("Missing permission: customer.manage");

        verify(commentRepository, never()).findByIdAndDeletedAtIsNull(any());
        verify(customerRepository, never()).findByIdAndDeletedAtIsNull(any());
        verify(commentRepository, never()).save(any());
    }

    private CustomerComment comment() {
        return new CustomerComment(customerId, UUID.randomUUID(), null, "Comment");
    }
}
