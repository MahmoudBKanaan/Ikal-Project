package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.customer.dto.PublicMenuItemRatingFeedResponse;
import com.ikal.ops.customer.service.PublicCustomerRatingQueryService;
import java.util.Objects;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/menu-items")
public class PublicCustomerRatingController {
    private final PublicCustomerRatingQueryService ratings;

    public PublicCustomerRatingController(PublicCustomerRatingQueryService ratings) {
        this.ratings = Objects.requireNonNull(ratings, "ratings is required");
    }

    @GetMapping("/{id}/ratings")
    public ApiResponse<PublicMenuItemRatingFeedResponse> getRatings(@PathVariable UUID id) {
        String locale = RequestContextHolder.get()
                .map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
        return ApiResponse.success(ratings.getForMenuItem(id, locale));
    }
}
