package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiMeta;
import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.customer.dto.CustomerLoyaltyResponse;
import com.ikal.ops.customer.service.CustomerLoyaltyService;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/loyalty")
public class CustomerLoyaltyController {
    private final CustomerLoyaltyService service;

    public CustomerLoyaltyController(CustomerLoyaltyService service) {
        this.service = Objects.requireNonNull(service, "service is required");
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<CustomerLoyaltyResponse> get(CurrentUser currentUser) {
        String locale = RequestContextHolder.get().map(context -> context.locale())
                .orElse(ApiMeta.DEFAULT_LOCALE);
        return ApiResponse.success(service.get(currentUser, locale));
    }
}
