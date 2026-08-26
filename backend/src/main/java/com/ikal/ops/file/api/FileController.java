package com.ikal.ops.file.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.dto.FileScanStatusResponse;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.file.service.FileLifecycleService;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The canonical authenticated file lifecycle defined by KB section 61.38. */
@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    private final FileLifecycleService lifecycle;

    public FileController(FileLifecycleService lifecycle) {
        this.lifecycle = Objects.requireNonNull(lifecycle, "lifecycle is required");
    }

    @PostMapping("/upload-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createFileUploadRequest")
    @PreAuthorize("hasAuthority('file.manage')")
    public ApiResponse<UploadRequestResponse> createFileUploadRequest(
            CurrentUser currentUser,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @Valid @RequestBody CreateUploadRequest request) {
        return ApiResponse.success(lifecycle.createUploadRequest(request, idempotencyKey, currentUser));
    }

    @PostMapping("/upload-requests/{id}/complete")
    @Operation(operationId = "completeFileUploadRequest")
    @PreAuthorize("hasAuthority('file.manage')")
    public ApiResponse<FileAssetResponse> completeFileUploadRequest(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return ApiResponse.success(lifecycle.completeUploadRequest(id, idempotencyKey, currentUser));
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getFileMetadata")
    @PreAuthorize("hasAnyAuthority('file.manage','file.sensitive.download')")
    public ApiResponse<FileAssetResponse> getFileMetadata(@PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(lifecycle.metadata(id, currentUser));
    }

    @GetMapping("/{id}/scan-status")
    @Operation(operationId = "getFileScanStatus")
    @PreAuthorize("hasAnyAuthority('file.manage','file.sensitive.download')")
    public ApiResponse<FileScanStatusResponse> getFileScanStatus(
            @PathVariable UUID id, CurrentUser currentUser) {
        return ApiResponse.success(lifecycle.scanStatus(id, currentUser));
    }

    @PostMapping("/{id}/download-url")
    @Operation(operationId = "createFileDownloadUrl")
    @PreAuthorize("hasAnyAuthority('file.manage','file.sensitive.download')")
    public ApiResponse<SignedDownloadUrl> createFileDownloadUrl(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return ApiResponse.success(lifecycle.downloadUrl(id, idempotencyKey, currentUser));
    }

    @PostMapping("/{id}/deactivate")
    @Operation(operationId = "deactivateFile")
    @PreAuthorize("hasAuthority('file.manage')")
    public ApiResponse<FileAssetResponse> deactivateFile(
            @PathVariable UUID id,
            CurrentUser currentUser,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return ApiResponse.success(lifecycle.deactivate(id, idempotencyKey, currentUser));
    }
}
