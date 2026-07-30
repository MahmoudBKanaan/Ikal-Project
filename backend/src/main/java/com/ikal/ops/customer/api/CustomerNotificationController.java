package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.customer.service.CustomerNotificationListService;
import com.ikal.ops.notification.dto.CustomerNotificationSummary;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/notifications")
public class CustomerNotificationController {
    private final CustomerNotificationListService notificationListService;

    public CustomerNotificationController(CustomerNotificationListService notificationListService) {
        this.notificationListService = Objects.requireNonNull(
                notificationListService, "notificationListService is required");
    }

    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<CustomerNotificationSummary>> list(
            CurrentUser currentUser,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(notificationListService.list(
                PaginationRequest.of(page, size), currentUser));
    }
}
