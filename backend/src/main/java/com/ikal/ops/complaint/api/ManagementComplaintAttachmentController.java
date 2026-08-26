package com.ikal.ops.complaint.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.complaint.service.ManagementComplaintAttachmentService;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/complaints")
public class ManagementComplaintAttachmentController {
    private final ManagementComplaintAttachmentService service;

    public ManagementComplaintAttachmentController(ManagementComplaintAttachmentService service) {
        this.service = Objects.requireNonNull(service);
    }

    @GetMapping("/{complaintId}/attachments/{attachmentId}/download-url")
    @PreAuthorize("hasAuthority('complaint.read')")
    public ApiResponse<SignedDownloadUrl> createDownloadUrl(
            @PathVariable UUID complaintId,
            @PathVariable UUID attachmentId,
            CurrentUser currentUser) {
        return ApiResponse.success(service.createDownloadUrl(
                complaintId, attachmentId, currentUser));
    }
}
