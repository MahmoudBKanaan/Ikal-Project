package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.security.CurrentUser;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

class FileServiceTest {
    private final FileUploadRequestService uploadRequestService =
            mock(FileUploadRequestService.class);
    private final FileUploadCompletionService uploadCompletionService =
            mock(FileUploadCompletionService.class);
    private final FileDownloadUrlService downloadUrlService =
            mock(FileDownloadUrlService.class);
    private final FileDeletionService deletionService = mock(FileDeletionService.class);
    private final FileService service = new FileService(
            uploadRequestService, uploadCompletionService, downloadUrlService, deletionService);

    @Test
    void isAProductionServiceBoundary() {
        assertThat(FileService.class).hasAnnotation(Service.class);
    }

    @Test
    void requiresEveryFileLifecycleCollaborator() {
        assertThatNullPointerException()
                .isThrownBy(() -> new FileService(
                        null, uploadCompletionService, downloadUrlService, deletionService))
                .withMessage("uploadRequestService is required");
        assertThatNullPointerException()
                .isThrownBy(() -> new FileService(
                        uploadRequestService, null, downloadUrlService, deletionService))
                .withMessage("uploadCompletionService is required");
        assertThatNullPointerException()
                .isThrownBy(() -> new FileService(
                        uploadRequestService, uploadCompletionService, null, deletionService))
                .withMessage("downloadUrlService is required");
        assertThatNullPointerException()
                .isThrownBy(() -> new FileService(
                        uploadRequestService, uploadCompletionService, downloadUrlService, null))
                .withMessage("deletionService is required");
    }

    @Test
    void delegatesUploadRequestCreation() {
        CurrentUser user = currentUser();
        CreateUploadRequest request = new CreateUploadRequest(
                "menu.png", "image/png", 128, FilePurpose.MENU_IMAGE);
        UploadRequestResponse expected = new UploadRequestResponse(
                UUID.randomUUID(),
                "menu.png",
                FilePurpose.MENU_IMAGE,
                new SignedUploadUrl(
                        URI.create("https://storage.example/signed-put"),
                        Instant.parse("2026-07-14T10:05:00Z"),
                        Map.of()));
        when(uploadRequestService.create(request, user)).thenReturn(expected);

        assertThat(service.createUploadRequest(request, user)).isSameAs(expected);

        verify(uploadRequestService).create(request, user);
    }

    @Test
    void delegatesUploadCompletion() {
        CurrentUser user = currentUser();
        UUID requestId = UUID.randomUUID();
        FileAssetResponse expected = fileAssetResponse(user);
        when(uploadCompletionService.complete(requestId, user)).thenReturn(expected);

        assertThat(service.completeUpload(requestId, user)).isSameAs(expected);

        verify(uploadCompletionService).complete(requestId, user);
    }

    @Test
    void delegatesSignedDownloadUrlCreation() {
        CurrentUser user = currentUser();
        UUID fileId = UUID.randomUUID();
        SignedDownloadUrl expected = new SignedDownloadUrl(
                URI.create("https://storage.example/signed-get"),
                Instant.parse("2026-07-14T10:10:00Z"));
        when(downloadUrlService.create(fileId, user)).thenReturn(expected);

        assertThat(service.createDownloadUrl(fileId, user)).isSameAs(expected);

        verify(downloadUrlService).create(fileId, user);
    }

    @Test
    void delegatesFileDeactivation() {
        CurrentUser user = currentUser();
        UUID fileId = UUID.randomUUID();
        FileAssetResponse expected = fileAssetResponse(user);
        when(deletionService.deactivate(fileId, user)).thenReturn(expected);

        assertThat(service.deactivate(fileId, user)).isSameAs(expected);

        verify(deletionService).deactivate(fileId, user);
    }

    private CurrentUser currentUser() {
        return new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "file-user", Set.of("file.manage"), Set.of());
    }

    private FileAssetResponse fileAssetResponse(CurrentUser user) {
        return new FileAssetResponse(
                UUID.randomUUID(),
                user.ikalCompanyId(),
                null,
                null,
                "menu.png",
                "image/png",
                128,
                FilePurpose.MENU_IMAGE,
                FileScanStatus.CLEAN,
                FileStatus.ACTIVE,
                user.userId(),
                Instant.parse("2026-07-14T10:00:00Z"));
    }
}
