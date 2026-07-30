package com.ikal.ops.file.api;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.service.FileService;
import com.ikal.ops.security.CurrentUser;
import jakarta.validation.Valid;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/files")
public class FileController {
    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = Objects.requireNonNull(fileService, "fileService is required");
    }

    @PostMapping("/upload-request")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('file.manage')")
    public ApiResponse<UploadRequestResponse> createUploadRequest(
            CurrentUser currentUser,
            @Valid @RequestBody CreateUploadRequest request) {
        return ApiResponse.success(fileService.createUploadRequest(request, currentUser));
    }

    @PostMapping("/upload-request/{id}/complete")
    @PreAuthorize("hasAuthority('file.manage')")
    public ApiResponse<FileAssetResponse> completeUpload(
            @org.springframework.web.bind.annotation.PathVariable UUID id,
            CurrentUser currentUser) {
        return ApiResponse.success(fileService.completeUpload(id, currentUser));
    }

    @GetMapping("/{id}/download-url")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<SignedDownloadUrl> createDownloadUrl(
            @org.springframework.web.bind.annotation.PathVariable UUID id,
            CurrentUser currentUser) {
        return ApiResponse.success(fileService.createDownloadUrl(id, currentUser));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<FileAssetResponse> deactivateFile(
            @org.springframework.web.bind.annotation.PathVariable UUID id,
            CurrentUser currentUser) {
        return ApiResponse.success(fileService.deactivate(id, currentUser));
    }
}
