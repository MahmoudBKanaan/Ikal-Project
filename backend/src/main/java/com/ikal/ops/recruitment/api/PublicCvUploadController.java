package com.ikal.ops.recruitment.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.file.dto.ApplicantCvFileReceipt;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.recruitment.dto.PublicCvUploadCompletionRequest;
import com.ikal.ops.recruitment.dto.PublicCvUploadRequest;
import com.ikal.ops.recruitment.service.PublicCvUploadService;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/job-applications/cv")
public class PublicCvUploadController {
    private final PublicCvUploadService uploads;

    public PublicCvUploadController(PublicCvUploadService uploads) {
        this.uploads = Objects.requireNonNull(uploads, "uploads is required");
    }

    @PostMapping("/upload-request")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ApplicantCvUploadGrant> create(
            @Valid @RequestBody PublicCvUploadRequest request) {
        return ApiResponse.success(uploads.create(request, clientIp()));
    }

    @PostMapping("/upload-request/{id}/complete")
    public ApiResponse<ApplicantCvFileReceipt> complete(@PathVariable UUID id,
            @Valid @RequestBody PublicCvUploadCompletionRequest request) {
        return ApiResponse.success(uploads.complete(id, request.completionToken()));
    }

    private static String clientIp() {
        return RequestContextHolder.get().map(context -> context.ipAddress())
                .filter(Objects::nonNull).orElse("unknown");
    }
}
