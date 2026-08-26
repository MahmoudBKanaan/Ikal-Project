package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.ManagementContactMessageSummary;
import com.ikal.ops.content.dto.ManagementContactMessageDetail;
import com.ikal.ops.content.dto.ContentManagementDtos.ContactMessageResolveRequest;
import com.ikal.ops.content.service.ContactMessageManagementService;
import com.ikal.ops.content.service.ManagementContactMessageSearchService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/content/contact-messages")
public class ContactMessageManagementController {
    private final ManagementContactMessageSearchService messages;
    private final ContactMessageManagementService workflow;

    public ContactMessageManagementController(ManagementContactMessageSearchService messages) {
        this(messages, null);
    }

    @Autowired
    public ContactMessageManagementController(ManagementContactMessageSearchService messages,
            ContactMessageManagementService workflow) {
        this.messages = Objects.requireNonNull(messages, "messages is required");
        this.workflow = workflow;
    }

    @GetMapping
    @Operation(operationId = "searchContactMessages")
    @PreAuthorize("hasAuthority('content.contact_message.read')")
    public ApiResponse<List<ManagementContactMessageSummary>> searchContactMessages(
            CurrentUser actor,
            @RequestParam(required = false) ContactMessageStatus status,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(messages.search(status, query, actor));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getContactMessage")
    @PreAuthorize("hasAuthority('content.contact_message.read')")
    public ApiResponse<ManagementContactMessageDetail> getContactMessage(@PathVariable UUID id,
            CurrentUser actor) {
        return ApiResponse.success(requiredWorkflow().get(id, actor));
    }

    @PostMapping("/{id}/resolve")
    @Operation(operationId = "resolveContactMessage")
    @PreAuthorize("hasAuthority('content.manage')")
    public ApiResponse<ManagementContactMessageDetail> resolveContactMessage(@PathVariable UUID id,
            @RequestHeader("Idempotency-Key") String key,
            @Valid @RequestBody ContactMessageResolveRequest request, CurrentUser actor) {
        return ApiResponse.success(requiredWorkflow().resolve(id, request.resolutionNote(), key, actor));
    }

    private ContactMessageManagementService requiredWorkflow() {
        return Objects.requireNonNull(workflow, "contact message workflow is required");
    }
}
