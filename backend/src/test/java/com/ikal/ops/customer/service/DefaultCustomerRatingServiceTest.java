package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.customer.dto.CreateCustomerRatingCommand;
import com.ikal.ops.customer.dto.CustomerRatingEligibilityResponse;
import com.ikal.ops.customer.repository.CustomerRatingRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.order.service.CompletedOrderRatingEligibility;
import com.ikal.ops.security.CurrentUser;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultCustomerRatingServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private CustomerRatingRepository ratingRepository;
    @Mock private CompletedOrderRatingEligibility orderEligibility;
    @Mock private Customer customer;

    private DefaultCustomerRatingService service;
    private CurrentUser user;
    private UUID companyId;
    private UUID customerId;

    @BeforeEach
    void setUp() {
        customerId = UUID.randomUUID();
        companyId = UUID.randomUUID();
        user = new CurrentUser(UUID.randomUUID(), companyId, "customer", Set.of(), Set.of());
        service = new DefaultCustomerRatingService(
                customerRepository, ratingRepository, orderEligibility);
        lenient().when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.of(customer));
        lenient().when(customer.getId()).thenReturn(customerId);
        lenient().when(customer.getIkalCompanyId()).thenReturn(companyId);
        lenient().when(orderEligibility.isCompletedOrderOwnedBy(any(), any(), any())).thenReturn(true);
        lenient()
                .when(orderEligibility.isCompletedOwnedOrderContainingMenuItem(any(), any(), any(), any()))
                .thenReturn(true);
    }

    @Test
    void createsPendingArabicRatingForServerResolvedCustomer() {
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        when(ratingRepository.existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
                customerId, orderId, menuItemId)).thenReturn(false);
        when(ratingRepository.saveAndFlush(any(CustomerRating.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerRating rating = service.create(new CreateCustomerRatingCommand(
                orderId, menuItemId, 5, "تجربة ممتازة وطعام لذيذ"), user);

        assertThat(rating.getCustomerId()).isEqualTo(customerId);
        assertThat(rating.getOrderId()).isEqualTo(orderId);
        assertThat(rating.getMenuItemId()).isEqualTo(menuItemId);
        assertThat(rating.getRating()).isEqualTo(5);
        assertThat(rating.getComment()).isEqualTo("تجربة ممتازة وطعام لذيذ");
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.PENDING_MODERATION);
        assertThat(rating.getCreatedBy()).isEqualTo(user.userId());
        verify(ratingRepository).saveAndFlush(rating);
    }

    @Test
    void supportsOrderLevelRatingWithoutMenuItem() {
        UUID orderId = UUID.randomUUID();
        when(ratingRepository
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
                        customerId, orderId)).thenReturn(false);
        when(ratingRepository.saveAndFlush(any(CustomerRating.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerRating rating = service.create(
                new CreateCustomerRatingCommand(orderId, null, 4, null), user);

        assertThat(rating.getMenuItemId()).isNull();
        assertThat(rating.getComment()).isNull();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
    }

    @Test
    void autoApprovesCompletedOrderRatingWhenCommentIsAbsent() {
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        when(ratingRepository.existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
                customerId, orderId, menuItemId)).thenReturn(false);
        when(ratingRepository.saveAndFlush(any(CustomerRating.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        CustomerRating rating = service.create(
                new CreateCustomerRatingCommand(orderId, menuItemId, 5, "   "), user);

        assertThat(rating.getComment()).isNull();
        assertThat(rating.getStatus()).isEqualTo(RatingStatus.APPROVED);
        verify(ratingRepository).saveAndFlush(rating);
    }

    @Test
    void rejectsInvalidRatingBeforeSaving() {
        UUID orderId = UUID.randomUUID();
        when(ratingRepository
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
                        customerId, orderId)).thenReturn(false);

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, null, 6, "Invalid"), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("rating must be between 1 and 5");
        verify(ratingRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDuplicateOrderTargetBeforeSaving() {
        UUID orderId = UUID.randomUUID();
        when(ratingRepository
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
                        customerId, orderId)).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                new CreateCustomerRatingCommand(orderId, null, 5, null), user))
                .isInstanceOf(DuplicateCustomerRatingException.class)
                .hasMessage("customer rating already exists for order target");
        verify(ratingRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsNonCompletedOrForeignOrderBeforeDuplicateLookup() {
        UUID orderId = UUID.randomUUID();
        when(orderEligibility.isCompletedOrderOwnedBy(orderId, companyId, customerId))
                .thenReturn(false);

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, null, 5, null), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(ratingRepository, never())
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(any(), any());
        verify(ratingRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsDuplicateMenuItemTargetBeforeSaving() {
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        when(ratingRepository.existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
                customerId, orderId, menuItemId)).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, menuItemId, 5, null), user))
                .isInstanceOf(DuplicateCustomerRatingException.class);
        verify(ratingRepository, never()).saveAndFlush(any());
    }

    @Test
    void translatesConcurrentUniqueConstraintRaceToControlledDuplicateRejection() {
        UUID orderId = UUID.randomUUID();
        when(ratingRepository
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
                        customerId, orderId)).thenReturn(false);
        when(ratingRepository.saveAndFlush(any(CustomerRating.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "insert failed",
                        new RuntimeException("uq_customer_ratings_customer_order_item")));

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, null, 5, null), user))
                .isInstanceOf(DuplicateCustomerRatingException.class)
                .hasMessage("customer rating already exists for order target");
    }

    @Test
    void translatesConcurrentMenuItemRatingRaceToControlledDuplicateRejection() {
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        when(ratingRepository.existsByCustomerIdAndOrderIdAndMenuItemIdAndDeletedAtIsNull(
                customerId, orderId, menuItemId)).thenReturn(false);
        when(ratingRepository.saveAndFlush(any(CustomerRating.class)))
                .thenThrow(new DataIntegrityViolationException(
                        "insert failed",
                        new RuntimeException("uq_customer_ratings_customer_order_item")));

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, menuItemId, 5, null), user))
                .isInstanceOf(DuplicateCustomerRatingException.class)
                .hasMessage("customer rating already exists for order target");
    }

    @Test
    void doesNotMisclassifyOtherDatabaseConstraintFailuresAsDuplicateAbuse() {
        UUID orderId = UUID.randomUUID();
        when(ratingRepository
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(
                        customerId, orderId)).thenReturn(false);
        DataIntegrityViolationException failure = new DataIntegrityViolationException(
                "other constraint", new RuntimeException("ck_customer_ratings_value"));
        when(ratingRepository.saveAndFlush(any(CustomerRating.class))).thenThrow(failure);

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, null, 5, null), user))
                .isSameAs(failure);
    }

    @Test
    void rejectsItemRatingWhenCompletedOrderDoesNotContainTheMenuItem() {
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        when(orderEligibility.isCompletedOwnedOrderContainingMenuItem(
                        orderId, companyId, customerId, menuItemId))
                .thenReturn(false);

        assertThatThrownBy(() -> service.create(
                        new CreateCustomerRatingCommand(orderId, menuItemId, 5, null), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(ratingRepository, never()).saveAndFlush(any());
    }

    @Test
    void returnsEligibleCompletedOrderThatContainsTheMenuItem() {
        UUID menuItemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(orderEligibility.findEligibleCompletedOrderForMenuItem(companyId, customerId, menuItemId))
                .thenReturn(Optional.of(orderId));

        CustomerRatingEligibilityResponse response = service.eligibility(menuItemId, user);

        assertThat(response.eligible()).isTrue();
        assertThat(response.orderId()).isEqualTo(orderId);
        assertThat(response.menuItemId()).isEqualTo(menuItemId);
        assertThat(response.alreadyRated()).isFalse();
    }

    @Test
    void reportsAlreadyRatedWhenNoUnusedCompletedOrderRemains() {
        UUID menuItemId = UUID.randomUUID();
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(user.userId()))
                .thenReturn(Optional.of(customer));
        when(orderEligibility.findEligibleCompletedOrderForMenuItem(companyId, customerId, menuItemId))
                .thenReturn(Optional.empty());
        when(orderEligibility.hasCompletedOrderRatingForMenuItem(companyId, customerId, menuItemId))
                .thenReturn(true);

        CustomerRatingEligibilityResponse response = service.eligibility(menuItemId, user);

        assertThat(response.eligible()).isFalse();
        assertThat(response.orderId()).isNull();
        assertThat(response.alreadyRated()).isTrue();
    }

    @Test
    void rejectsIdentityWithoutCustomerProfileBeforeRatingLookup() {
        when(customerRepository.findForUpdateByAppUserId(user.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new CreateCustomerRatingCommand(
                        UUID.randomUUID(), null, 5, null), user))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(ratingRepository, never())
                .existsByCustomerIdAndOrderIdAndMenuItemIdIsNullAndDeletedAtIsNull(any(), any());
        verify(ratingRepository, never()).saveAndFlush(any());
    }
}
