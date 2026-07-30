package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.dto.CreateCustomerRatingCommand;
import com.ikal.ops.customer.repository.CustomerRatingRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.service.CompletedOrderRatingEligibility;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

@Service
public class DefaultCustomerRatingService implements CustomerRatingService {
    private final CustomerRepository customerRepository;
    private final CustomerRatingRepository ratingRepository;
    private final CompletedOrderRatingEligibility orderEligibility;

    public DefaultCustomerRatingService(
            CustomerRepository customerRepository,
            CustomerRatingRepository ratingRepository,
            CompletedOrderRatingEligibility orderEligibility) {
        this.customerRepository = Objects.requireNonNull(
                customerRepository, "customerRepository is required");
        this.ratingRepository = Objects.requireNonNull(
                ratingRepository, "ratingRepository is required");
        this.orderEligibility = Objects.requireNonNull(
                orderEligibility, "orderEligibility is required");
    }

    @Override
    @Transactional
    public CustomerRating create(CreateCustomerRatingCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        Customer customer = currentCustomerForUpdate(user);
        UUID orderId = Objects.requireNonNull(command.orderId(), "orderId is required");
        if (!orderEligibility.isCompletedOrderOwnedBy(
                orderId, user.ikalCompanyId(), customer.getId())) {
            throw NotFoundOrAccessDeniedException.forResource("completedOrder");
        }
        if (alreadyRated(customer.getId(), orderId, command.menuItemId())) {
            throw new DuplicateCustomerRatingException();
        }
        CustomerRating rating = new CustomerRating(
                customer.getId(), orderId, command.menuItemId(),
                command.rating(), command.comment());
        rating.markCreated(user.userId());
        try {
            return ratingRepository.saveAndFlush(rating);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateConstraint(exception)) {
                throw new DuplicateCustomerRatingException();
            }
            throw exception;
        }
    }

    private boolean alreadyRated(UUID customerId, UUID orderId, UUID menuItemId) {
        if (menuItemId == null) {
            return ratingRepository
                    .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
                            customerId, orderId);
        }
        return ratingRepository
                .existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
                        customerId, orderId, menuItemId);
    }

    private static boolean isDuplicateConstraint(DataIntegrityViolationException exception) {
        Throwable cause = exception.getMostSpecificCause();
        return cause.getMessage() != null
                && cause.getMessage().contains("uq_customer_ratings_customer_order_item");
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
