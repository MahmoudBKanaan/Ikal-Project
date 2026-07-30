package com.ikal.ops.notification.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.CreateRequest;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.Response;
import com.ikal.ops.notification.dto.NotificationTemplateManagementDtos.UpdateRequest;
import com.ikal.ops.notification.service.NotificationTemplateManagementService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications/templates")
public class NotificationTemplateManagementController {
    private final NotificationTemplateManagementService templates;

    public NotificationTemplateManagementController(NotificationTemplateManagementService templates) {
        this.templates = Objects.requireNonNull(templates, "templates is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('notification.read')")
    public ApiResponse<PageResponse<Response>> list(CurrentUser user,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.success(templates.list(PaginationRequest.of(page, size), user));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('notification.manage')")
    public ApiResponse<Response> create(CurrentUser user, @Valid @RequestBody CreateRequest request) {
        return ApiResponse.success(Response.from(templates.create(request.code(), request.titleEn(),
                request.titleAr(), request.bodyEn(), request.bodyAr(), request.channel(), user)));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAuthority('notification.manage')")
    public ApiResponse<Response> update(@PathVariable UUID id, CurrentUser user,
            @Valid @RequestBody UpdateRequest request) {
        return ApiResponse.success(Response.from(templates.update(id, request.titleEn(),
                request.titleAr(), request.bodyEn(), request.bodyAr(), request.channel(),
                request.status(), user)));
    }
}
