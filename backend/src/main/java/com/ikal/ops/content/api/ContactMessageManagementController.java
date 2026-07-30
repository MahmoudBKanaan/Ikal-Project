package com.ikal.ops.content.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.content.domain.ContactMessageStatus;
import com.ikal.ops.content.dto.ManagementContactMessageSummary;
import com.ikal.ops.content.service.ManagementContactMessageSearchService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Objects;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/content/contact-messages")
public class ContactMessageManagementController {
    private final ManagementContactMessageSearchService messages;

    public ContactMessageManagementController(ManagementContactMessageSearchService messages) {
        this.messages = Objects.requireNonNull(messages, "messages is required");
    }

    @GetMapping
    @PreAuthorize("hasAuthority('content.contact_message.read')")
    public ApiResponse<List<ManagementContactMessageSummary>> search(
            CurrentUser actor,
            @RequestParam(required = false) ContactMessageStatus status,
            @RequestParam(required = false) String query) {
        return ApiResponse.success(messages.search(status, query, actor));
    }
}
