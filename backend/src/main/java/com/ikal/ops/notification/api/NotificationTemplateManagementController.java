package com.ikal.ops.notification.api;

import static com.ikal.ops.notification.dto.NotificationManagementDtos.*;

import com.ikal.ops.common.api.*;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.*;
import com.ikal.ops.notification.service.NotificationManagementService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationTemplateManagementController {
    private static final String HISTORY_ACCESS =
            "hasAnyAuthority('notification.template.manage','notification.send')";
    private static final String TEMPLATE_ACCESS = "hasAuthority('notification.template.manage')";
    private static final String SEND_ACCESS = "hasAuthority('notification.send')";
    private final NotificationManagementService notifications;

    public NotificationTemplateManagementController(NotificationManagementService notifications) {
        this.notifications = notifications;
    }

    @GetMapping("/templates")
    @PreAuthorize(TEMPLATE_ACCESS)
    @Operation(operationId = "searchNotificationTemplates")
    public ApiResponse<PageResponse<Response>> searchNotificationTemplates(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            CurrentUser user) {
        return ApiResponse.success(notifications.searchTemplates(PaginationRequest.of(page, size), user));
    }

    @PostMapping("/templates")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(TEMPLATE_ACCESS)
    @Operation(operationId = "createNotificationTemplate")
    public ApiResponse<Response> createNotificationTemplate(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody CreateRequest request,
            CurrentUser user) {
        return ApiResponse.success(notifications.createTemplate(request, key, user));
    }

    @GetMapping("/templates/{id}")
    @PreAuthorize(TEMPLATE_ACCESS)
    @Operation(operationId = "getNotificationTemplate")
    public ApiResponse<Response> getNotificationTemplate(@PathVariable UUID id, CurrentUser user) {
        return ApiResponse.success(notifications.getTemplate(id, user));
    }

    @PatchMapping("/templates/{id}")
    @PreAuthorize(TEMPLATE_ACCESS)
    @Operation(operationId = "updateNotificationTemplate")
    public ApiResponse<Response> updateNotificationTemplate(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody UpdateRequest request,
            CurrentUser user) {
        return ApiResponse.success(notifications.updateTemplate(id, request, key, user));
    }

    @PostMapping("/templates/{id}/preview")
    @PreAuthorize(TEMPLATE_ACCESS)
    @Operation(operationId = "previewNotificationTemplate")
    public ApiResponse<PreviewResponse> previewNotificationTemplate(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody PreviewRequest request,
            CurrentUser user) {
        return ApiResponse.success(notifications.previewTemplate(id, request, key, user));
    }

    @PostMapping("/send")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(SEND_ACCESS)
    @Operation(operationId = "sendNotification")
    public ApiResponse<NotificationResponse> sendNotification(
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody SendRequest request,
            CurrentUser user) {
        return ApiResponse.success(notifications.send(request, key, user));
    }

    @GetMapping
    @PreAuthorize(HISTORY_ACCESS)
    @Operation(operationId = "searchNotifications")
    public ApiResponse<PageResponse<NotificationResponse>> searchNotifications(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            CurrentUser user) {
        return ApiResponse.success(notifications.searchNotifications(
                PaginationRequest.of(page, size), user));
    }

    @GetMapping("/{id}/deliveries")
    @PreAuthorize(HISTORY_ACCESS)
    @Operation(operationId = "getNotificationDeliveries")
    public ApiResponse<PageResponse<DeliveryAttemptResponse>> getNotificationDeliveries(
            @PathVariable UUID id,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            CurrentUser user) {
        return ApiResponse.success(notifications.deliveries(
                id, PaginationRequest.of(page, size), user));
    }

    @PostMapping("/{id}/retry")
    @PreAuthorize(SEND_ACCESS)
    @Operation(operationId = "retryNotificationDelivery")
    public ApiResponse<NotificationResponse> retryNotificationDelivery(
            @PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            CurrentUser user) {
        return ApiResponse.success(notifications.retry(id, key, user));
    }
}
