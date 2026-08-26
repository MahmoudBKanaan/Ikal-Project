package com.ikal.ops.customer.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.complaint.dto.ComplaintAttachmentDtos;
import com.ikal.ops.complaint.service.CustomerComplaintAttachmentService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/customer/complaints")
@PreAuthorize("isAuthenticated()")
public class CustomerComplaintAttachmentController {
    private final CustomerComplaintAttachmentService service;

    public CustomerComplaintAttachmentController(CustomerComplaintAttachmentService service) {
        this.service = Objects.requireNonNull(service);
    }

    @PostMapping("/attachments/upload-request")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ComplaintAttachmentDtos.UploadGrant> requestUpload(
            CurrentUser currentUser,
            @Valid @RequestBody ComplaintAttachmentDtos.UploadRequest request) {
        return ApiResponse.success(service.requestUpload(request, currentUser));
    }

    @PostMapping("/attachments/upload-request/{id}/complete")
    public ApiResponse<ComplaintAttachmentDtos.UploadResult> completeUpload(
            CurrentUser currentUser, @PathVariable UUID id) {
        return ApiResponse.success(service.completeUpload(id, currentUser));
    }

    @PostMapping("/{complaintId}/attachments")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ComplaintAttachmentDtos.AttachmentResponse> attach(
            CurrentUser currentUser, @PathVariable UUID complaintId,
            @Valid @RequestBody ComplaintAttachmentDtos.AttachRequest request) {
        return ApiResponse.success(service.attach(complaintId, request, currentUser));
    }
}
