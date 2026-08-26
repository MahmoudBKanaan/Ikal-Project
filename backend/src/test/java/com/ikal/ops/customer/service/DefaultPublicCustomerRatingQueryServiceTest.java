package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.customer.repository.CustomerRatingRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultPublicCustomerRatingQueryServiceTest {
    @Mock private MenuPublicQueryService menuQueries;
    @Mock private CustomerRatingRepository ratingRepository;
    @Mock private CustomerRepository customerRepository;

    private DefaultPublicCustomerRatingQueryService service;

    @BeforeEach
    void setUp() {
        service = new DefaultPublicCustomerRatingQueryService(
                menuQueries, ratingRepository, customerRepository);
    }

    @Test
    void returnsApprovedRatingsWithAuthoritativeAggregateAndPrivacyReducedNames() {
        UUID menuItemId = UUID.randomUUID();
        UUID customerId = UUID.randomUUID();
        Customer customer = new Customer(
                UUID.randomUUID(), UUID.randomUUID(), "محمد الخالدي", "+966500000001", null);
        ReflectionTestUtils.setField(customer, "id", customerId);
        CustomerRating five = approved(customerId, menuItemId, 5, "ممتاز", "2026-08-16T12:00:00Z");
        CustomerRating three = approved(customerId, menuItemId, 3, null, "2026-08-15T12:00:00Z");
        when(ratingRepository
                .findByMenuItemIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        menuItemId, RatingStatus.APPROVED))
                .thenReturn(List.of(five, three));
        when(customerRepository.findAllByIdInAndDeletedAtIsNull(java.util.Set.of(customerId)))
                .thenReturn(List.of(customer));

        var feed = service.getForMenuItem(menuItemId, "ar");

        verify(menuQueries).getMenuItem(menuItemId, "ar");
        assertThat(feed.average()).isEqualByComparingTo("4.0");
        assertThat(feed.total()).isEqualTo(2);
        assertThat(feed.distribution()).containsEntry(5, 1L).containsEntry(3, 1L)
                .containsEntry(4, 0L).containsEntry(2, 0L).containsEntry(1, 0L);
        assertThat(feed.ratings()).extracting(rating -> rating.rating()).containsExactly(5, 3);
        assertThat(feed.ratings().getFirst().displayName()).isEqualTo("محمد ا.");
        assertThat(feed.ratings()).allMatch(rating -> rating.verifiedPurchase());
    }

    @Test
    void returnsACompleteZeroDistributionWhenNoApprovedRatingsExist() {
        UUID menuItemId = UUID.randomUUID();
        when(ratingRepository
                .findByMenuItemIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        menuItemId, RatingStatus.APPROVED))
                .thenReturn(List.of());
        var feed = service.getForMenuItem(menuItemId, "en");

        assertThat(feed.average()).isEqualByComparingTo("0.0");
        assertThat(feed.total()).isZero();
        assertThat(feed.distribution()).containsExactlyInAnyOrderEntriesOf(
                java.util.Map.of(5, 0L, 4, 0L, 3, 0L, 2, 0L, 1, 0L));
        assertThat(feed.ratings()).isEmpty();
    }

    private static CustomerRating approved(
            UUID customerId, UUID menuItemId, int score, String comment, String createdAt) {
        CustomerRating rating = new CustomerRating(
                customerId, UUID.randomUUID(), menuItemId, score, comment);
        rating.approve();
        ReflectionTestUtils.setField(rating, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(rating, "createdAt", Instant.parse(createdAt));
        return rating;
    }
}
