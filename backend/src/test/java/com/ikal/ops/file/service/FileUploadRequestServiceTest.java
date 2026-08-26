package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.common.exception.UploadException.UploadFailureReason;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

class FileUploadRequestServiceTest {
    private final SignedUploadService signedUploadService = mock(SignedUploadService.class);
    private final PermissionService permissionService = mock(PermissionService.class);
    private final FileUploadTicketRepository ticketRepository = mock(FileUploadTicketRepository.class);
    private final FileUploadRequestService service =
            new FileUploadRequestService(signedUploadService, permissionService, ticketRepository);

    @Test
    void validatesAndCreatesPrivateUploadRequestWithSanitizedArabicName() {
        CurrentUser user = user();
        SignedUploadUrl signed = new SignedUploadUrl(
                URI.create("https://storage.example/signed-put"),
                Instant.parse("2026-07-14T10:05:00Z"),
                Map.of("Content-Type", "image/png", "Content-Length", "1024"));
        when(signedUploadService.createGrant("image/png", 1024))
                .thenReturn(new SignedUploadGrant("files/123e4567-e89b-12d3-a456-426614174000", signed));
        when(ticketRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        CreateUploadRequest request = new CreateUploadRequest(
                "  folder/قائمة\\الصيف.png  ", " IMAGE/PNG ", 1024,
                FilePurpose.MENU_IMAGE);

        UploadRequestResponse response = service.create(request, user);

        verify(permissionService).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(signedUploadService).createGrant("image/png", 1024);
        assertThat(response.safeDisplayFilename()).isEqualTo("folderقائمةالصيف.png");
        assertThat(response.purpose()).isEqualTo(FilePurpose.MENU_IMAGE);
        assertThat(response.upload()).isSameAs(signed);
    }

    @Test
    void rejectsExecutableExtensionBeforeSigning() {
        CurrentUser user = user();

        assertThatThrownBy(() -> service.create(new CreateUploadRequest(
                        "payload.exe", "application/octet-stream", 10,
                        FilePurpose.OTHER), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("filename extension is not allowed");

        verify(signedUploadService, never()).createGrant(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void rejectsMimeMismatchBeforeSigningOrPersistingUploadTicket() {
        CurrentUser user = user();
        CreateUploadRequest request = new CreateUploadRequest(
                "شهادة.pdf", "image/png", 512, FilePurpose.LEGAL_ENTITY_CERTIFICATE);

        assertThatThrownBy(() -> service.create(request, user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("contentType does not match filename extension");

        verify(permissionService).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(signedUploadService, never()).createGrant(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void rejectedSizeNeverCreatesAnUploadTicket() {
        CurrentUser user = user();
        long oversized = 10 * 1024 * 1024L + 1;
        when(signedUploadService.createGrant("application/pdf", oversized))
                .thenThrow(UploadException.tooLarge());

        assertThatThrownBy(() -> service.create(new CreateUploadRequest(
                        "document.pdf", "application/pdf", oversized,
                        FilePurpose.OTHER), user))
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason())
                                .contains(UploadFailureReason.FILE_TOO_LARGE));

        verify(permissionService).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void rejectsMenuImageLargerThanOneMegabyteBeforeSigning() {
        CurrentUser user = user();
        long oversizedMenuImage = 1024L * 1024L + 1L;

        assertThatThrownBy(() -> service.create(new CreateUploadRequest(
                        "menu.png", "image/png", oversizedMenuImage,
                        FilePurpose.MENU_IMAGE), user))
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason())
                                .contains(UploadFailureReason.FILE_TOO_LARGE));

        verify(permissionService).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
        verify(signedUploadService, never()).createGrant(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
        verify(ticketRepository, never()).save(any());
    }

    @Test
    void acceptsWebpCategoryIconAtOneMegabyte() {
        CurrentUser user = user();
        long maximumSize = 1024L * 1024L;
        SignedUploadUrl signed = new SignedUploadUrl(
                URI.create("https://storage.example/category-icon"),
                Instant.parse("2026-07-14T10:05:00Z"),
                Map.of("Content-Type", "image/webp", "Content-Length", String.valueOf(maximumSize)));
        when(signedUploadService.createGrant("image/webp", maximumSize))
                .thenReturn(new SignedUploadGrant(
                        "files/123e4567-e89b-12d3-a456-426614174001", signed));
        when(ticketRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        UploadRequestResponse response = service.create(new CreateUploadRequest(
                "category.webp", "image/webp", maximumSize,
                FilePurpose.CATEGORY_ICON), user);

        assertThat(response.purpose()).isEqualTo(FilePurpose.CATEGORY_ICON);
        verify(signedUploadService).createGrant("image/webp", maximumSize);
    }

    @Test
    void rejectsNonWebpOrOversizedCategoryIconBeforeSigning() {
        CurrentUser user = user();

        assertThatThrownBy(() -> service.create(new CreateUploadRequest(
                        "category.png", "image/png", 128,
                        FilePurpose.CATEGORY_ICON), user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("category icon must be a WebP image");
        assertThatThrownBy(() -> service.create(new CreateUploadRequest(
                        "category.webp", "image/webp", 1024L * 1024L + 1L,
                        FilePurpose.CATEGORY_ICON), user))
                .isInstanceOf(UploadException.class);

        verify(signedUploadService, never()).createGrant(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void deniedFileManagePermissionPreventsSigningAndTicketPersistence() {
        CurrentUser user = user();
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService).require(user, "file.manage", scope);

        assertThatThrownBy(() -> service.create(new CreateUploadRequest(
                        "menu.png", "image/png", 128, FilePurpose.MENU_IMAGE), user))
                .isInstanceOf(AccessDeniedException.class);

        verify(signedUploadService, never()).createGrant(
                org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
        verify(ticketRepository, never()).save(any());
    }

    private static CurrentUser user() {
        UUID companyId = UUID.randomUUID();
        return new CurrentUser(
                UUID.randomUUID(), companyId, "upload-user", Set.of("file.manage"), Set.of());
    }
}
