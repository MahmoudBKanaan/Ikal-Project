package com.ikal.ops.file.service;

import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.security.CurrentUser;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** Application facade for the file lifecycle exposed by the file API. */
@Service
public class FileService {
    private final FileUploadRequestService uploadRequestService;
    private final FileUploadCompletionService uploadCompletionService;
    private final FileDownloadUrlService downloadUrlService;
    private final FileDeletionService deletionService;

    public FileService(
            FileUploadRequestService uploadRequestService,
            FileUploadCompletionService uploadCompletionService,
            FileDownloadUrlService downloadUrlService,
            FileDeletionService deletionService) {
        this.uploadRequestService = Objects.requireNonNull(
                uploadRequestService, "uploadRequestService is required");
        this.uploadCompletionService = Objects.requireNonNull(
                uploadCompletionService, "uploadCompletionService is required");
        this.downloadUrlService = Objects.requireNonNull(
                downloadUrlService, "downloadUrlService is required");
        this.deletionService = Objects.requireNonNull(deletionService, "deletionService is required");
    }

    public UploadRequestResponse createUploadRequest(
            CreateUploadRequest request, CurrentUser currentUser) {
        return uploadRequestService.create(request, currentUser);
    }

    public FileAssetResponse completeUpload(UUID uploadRequestId, CurrentUser currentUser) {
        return uploadCompletionService.complete(uploadRequestId, currentUser);
    }

    public SignedDownloadUrl createDownloadUrl(UUID fileId, CurrentUser currentUser) {
        return downloadUrlService.create(fileId, currentUser);
    }

    public FileAssetResponse deactivate(UUID fileId, CurrentUser currentUser) {
        return deletionService.deactivate(fileId, currentUser);
    }
}
