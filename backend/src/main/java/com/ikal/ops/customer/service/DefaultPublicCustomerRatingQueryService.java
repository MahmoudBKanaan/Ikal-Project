package com.ikal.ops.customer.service;

import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.customer.dto.PublicCustomerRatingResponse;
import com.ikal.ops.customer.dto.PublicMenuItemRatingFeedResponse;
import com.ikal.ops.customer.repository.CustomerRatingRepository;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.menu.service.MenuPublicQueryService;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultPublicCustomerRatingQueryService implements PublicCustomerRatingQueryService {
    private final MenuPublicQueryService menuQueries;
    private final CustomerRatingRepository ratings;
    private final CustomerRepository customers;

    public DefaultPublicCustomerRatingQueryService(
            MenuPublicQueryService menuQueries,
            CustomerRatingRepository ratings,
            CustomerRepository customers) {
        this.menuQueries = Objects.requireNonNull(menuQueries, "menuQueries is required");
        this.ratings = Objects.requireNonNull(ratings, "ratings is required");
        this.customers = Objects.requireNonNull(customers, "customers is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PublicMenuItemRatingFeedResponse getForMenuItem(UUID menuItemId, String locale) {
        Objects.requireNonNull(menuItemId, "menuItemId is required");
        // Reuse the canonical public catalog policy so inactive/unpublished items cannot be probed.
        menuQueries.getMenuItem(menuItemId, locale);

        List<CustomerRating> approved = ratings
                .findByMenuItemIdAndStatusAndDeletedAtIsNullOrderByCreatedAtDesc(
                        menuItemId, RatingStatus.APPROVED);
        Set<UUID> customerIds = approved.stream()
                .map(CustomerRating::getCustomerId)
                .collect(Collectors.toSet());
        Map<UUID, Customer> customerById = customerIds.isEmpty()
                ? Map.of()
                : customers.findAllByIdInAndDeletedAtIsNull(customerIds).stream()
                        .collect(Collectors.toMap(Customer::getId, Function.identity()));

        Map<Integer, Long> distribution = new LinkedHashMap<>();
        for (int value = 5; value >= 1; value--) {
            int ratingValue = value;
            distribution.put(value, approved.stream()
                    .filter(rating -> rating.getRating() == ratingValue)
                    .count());
        }
        BigDecimal average = approved.isEmpty()
                ? BigDecimal.ZERO.setScale(1)
                : BigDecimal.valueOf(approved.stream()
                        .mapToInt(CustomerRating::getRating)
                        .average()
                        .orElse(0))
                        .setScale(1, RoundingMode.HALF_UP);
        List<PublicCustomerRatingResponse> publicRatings = approved.stream()
                .map(rating -> new PublicCustomerRatingResponse(
                        rating.getId(),
                        publicDisplayName(customerById.get(rating.getCustomerId())),
                        rating.getRating(),
                        rating.getComment(),
                        rating.getCreatedAt(),
                        true))
                .toList();
        return new PublicMenuItemRatingFeedResponse(
                average, approved.size(), distribution, publicRatings);
    }

    private static String publicDisplayName(Customer customer) {
        if (customer == null || customer.getFullName() == null) {
            return null;
        }
        String[] names = customer.getFullName().trim().split("\\s+");
        if (names.length < 2 || names[1].isEmpty()) {
            return names[0];
        }
        int initialEnd = names[1].offsetByCodePoints(0, 1);
        return names[0] + " " + names[1].substring(0, initialEnd) + ".";
    }
}
