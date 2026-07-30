package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerComment;
import com.ikal.ops.customer.dto.CreateCustomerCommentCommand;
import com.ikal.ops.customer.repository.CustomerCommentRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultCustomerCommentService implements CustomerCommentService {
    private final CustomerRepository customerRepository;
    private final CustomerCommentRepository commentRepository;
    private final PermissionService permissionService;

    public DefaultCustomerCommentService(
            CustomerRepository customerRepository,
            CustomerCommentRepository commentRepository,
            PermissionService permissionService) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.commentRepository = Objects.requireNonNull(
                commentRepository, "commentRepository is required");
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
    }

    @Override
    @Transactional
    public CustomerComment create(CreateCustomerCommentCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Customer customer = currentCustomerForUpdate(user);
        CustomerComment comment = new CustomerComment(
                customer.getId(), command.menuItemId(), command.orderId(), command.body());
        comment.markCreated(user.userId());
        return commentRepository.save(comment);
    }

    @Override
    @Transactional
    public CustomerComment approve(UUID commentId, CurrentUser user) {
        return moderate(commentId, user, CustomerComment::approve);
    }

    @Override
    @Transactional
    public CustomerComment reject(UUID commentId, CurrentUser user) {
        return moderate(commentId, user, CustomerComment::reject);
    }

    @Override
    @Transactional
    public CustomerComment hide(UUID commentId, CurrentUser user) {
        return moderate(commentId, user, CustomerComment::hide);
    }

    private CustomerComment moderate(
            UUID commentId, CurrentUser user, java.util.function.Consumer<CustomerComment> action) {
        Objects.requireNonNull(commentId, "commentId is required");
        Objects.requireNonNull(user, "user is required");
        permissionService.require(user, "customer.manage",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        CustomerComment comment = commentRepository.findByIdAndDeletedAtIsNull(commentId)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customerComment"));
        Customer owner = customerRepository.findByIdAndDeletedAtIsNull(comment.getCustomerId())
                .filter(customer -> customer.getIkalCompanyId().equals(user.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customerComment"));
        if (!comment.belongsToCustomer(owner.getId())) {
            throw NotFoundOrAccessDeniedException.forResource("customerComment");
        }
        action.accept(comment);
        comment.markUpdated(user.userId());
        return commentRepository.save(comment);
    }

    private Customer currentCustomerForUpdate(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        Customer customer = customerRepository.findForUpdateByAppUserId(user.userId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
        if (!customer.getIkalCompanyId().equals(user.ikalCompanyId())) {
            throw NotFoundOrAccessDeniedException.forResource("customer");
        }
        return customer;
    }
}
