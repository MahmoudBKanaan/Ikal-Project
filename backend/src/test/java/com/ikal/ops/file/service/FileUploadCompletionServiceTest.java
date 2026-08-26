package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.FileUploadTicketStatus;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.integration.PrivateObjectMetadata;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.validation.FileSignatureValidator;
import com.ikal.ops.file.mapper.FileAssetMapper;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.access.AccessDeniedException;

class FileUploadCompletionServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-14T10:00:00Z");
    private final FileUploadTicketRepository ticketRepository = mock(FileUploadTicketRepository.class);
    private final FileAssetRepository assetRepository = mock(FileAssetRepository.class);
    private final PrivateObjectMetadataReader metadataReader = mock(PrivateObjectMetadataReader.class);
    private final PrivateObjectContentReader contentReader = mock(PrivateObjectContentReader.class);
    private final FileSignatureValidator signatureValidator = new FileSignatureValidator();
    private final FileAssetMapper mapper = mock(FileAssetMapper.class);
    private final PermissionService permissionService = mock(PermissionService.class);
    private final FileUploadCompletionService service = new FileUploadCompletionService(
            ticketRepository, assetRepository, metadataReader, contentReader, signatureValidator,
            mapper, permissionService, Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void completesBoundPrivateUploadAsPendingScanFileAsset() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(user, NOW.plusSeconds(300));
        FileAssetResponse expected = new FileAssetResponse(
                UUID.randomUUID(), user.ikalCompanyId(), null, null, "قائمة.png",
                "image/png", 1024, FilePurpose.MENU_IMAGE, FileScanStatus.PENDING,
                FileStatus.PENDING, user.userId(), NOW);
        when(ticketRepository.findByIdAndIkalCompanyId(requestId, user.ikalCompanyId()))
                .thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/png", 1024));
        validPng(ticket);
        when(assetRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponse(any())).thenReturn(expected);

        FileAssetResponse result = service.complete(requestId, user);

        assertThat(result).isSameAs(expected);
        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.COMPLETED);
        verify(permissionService).require(
                user, "file.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
        ArgumentCaptor<FileAsset> asset = ArgumentCaptor.forClass(FileAsset.class);
        verify(assetRepository).save(asset.capture());
        assertThat(asset.getValue().getScanStatus()).isEqualTo(FileScanStatus.PENDING);
        assertThat(asset.getValue().isVirusScanPending()).isTrue();
        assertThatThrownBy(() -> ticket.complete(NOW.plusSeconds(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("upload ticket has already been completed");
    }

    @Test
    void rejectsObjectMetadataMismatchWithoutCreatingAsset() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(user, NOW.plusSeconds(300));
        when(ticketRepository.findByIdAndIkalCompanyId(requestId, user.ikalCompanyId()))
                .thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("application/pdf", 1024));

        assertThatThrownBy(() -> service.complete(requestId, user))
                .isInstanceOf(UploadException.class);

        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        verify(assetRepository, never()).save(any());
    }

    @Test
    void rejectsTamperedObjectSizeWithoutCompletingTicketOrCreatingAsset() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(user, NOW.plusSeconds(300));
        when(ticketRepository.findByIdAndIkalCompanyId(requestId, user.ikalCompanyId()))
                .thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/png", 1025));

        assertThatThrownBy(() -> service.complete(requestId, user))
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason()).contains(
                                UploadException.UploadFailureReason.SIGNATURE_MISMATCH));

        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        verify(assetRepository, never()).save(any());
        verify(mapper, never()).toResponse(any());
    }

    @Test
    void acceptsEquivalentMimeCaseButStillLeavesAssetQuarantinedForScanning() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(user, NOW.plusSeconds(300));
        FileAssetResponse expected = new FileAssetResponse(
                UUID.randomUUID(), user.ikalCompanyId(), null, null, "menu.png",
                "image/png", 1024, FilePurpose.MENU_IMAGE, FileScanStatus.PENDING,
                FileStatus.PENDING, user.userId(), NOW);
        when(ticketRepository.findByIdAndIkalCompanyId(requestId, user.ikalCompanyId()))
                .thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("IMAGE/PNG", 1024));
        validPng(ticket);
        when(assetRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponse(any())).thenReturn(expected);

        service.complete(requestId, user);

        ArgumentCaptor<FileAsset> asset = ArgumentCaptor.forClass(FileAsset.class);
        verify(assetRepository).save(asset.capture());
        assertThat(asset.getValue().getScanStatus()).isEqualTo(FileScanStatus.PENDING);
        assertThat(asset.getValue().getStatus()).isEqualTo(FileStatus.PENDING);
        assertThat(asset.getValue().hasPassedVirusScan()).isFalse();
    }

    @Test
    void rejectsSpoofedMagicBytesBeforeCompletingTicketCreatingAssetOrScanning() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(user, NOW.plusSeconds(300));
        when(ticketRepository.findByIdAndIkalCompanyId(requestId, user.ikalCompanyId()))
                .thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/png", 1024));
        when(contentReader.readPrivate(ticket.getStorageKey(), ticket.getSizeBytes()))
                .thenReturn("<script>not a png</script>".getBytes(java.nio.charset.StandardCharsets.UTF_8));

        assertThatThrownBy(() -> service.complete(requestId, user))
                .isInstanceOfSatisfying(UploadException.class, exception ->
                        assertThat(exception.reason()).contains(
                                UploadException.UploadFailureReason.SIGNATURE_MISMATCH));

        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        verify(assetRepository, never()).save(any());
        verify(mapper, never()).toResponse(any());
    }

    @Test
    void interruptedUploadWithoutObjectRemainsRetryableAndCreatesNoAsset() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        FileUploadTicket ticket = ticket(user, NOW.plusSeconds(300));
        when(ticketRepository.findByIdAndIkalCompanyId(requestId, user.ikalCompanyId()))
                .thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenThrow(new IllegalStateException("private object is unavailable"));

        assertThatThrownBy(() -> service.complete(requestId, user))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("private object is unavailable");

        assertThat(ticket.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        verify(contentReader, never()).readPrivate(any(), org.mockito.ArgumentMatchers.anyLong());
        verify(assetRepository, never()).save(any());
    }

    @Test
    void deniedFileManagePermissionPreventsTicketAndObjectAccess() {
        CurrentUser user = user();
        UUID requestId = UUID.randomUUID();
        RequiredScope scope = RequiredScope.ikalCompany(user.ikalCompanyId());
        doThrow(new AccessDeniedException("denied"))
                .when(permissionService).require(user, "file.manage", scope);

        assertThatThrownBy(() -> service.complete(requestId, user))
                .isInstanceOf(AccessDeniedException.class);

        verify(ticketRepository, never()).findByIdAndIkalCompanyId(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(metadataReader, never()).headPrivate(org.mockito.ArgumentMatchers.anyString());
        verify(assetRepository, never()).save(any());
    }

    private static FileUploadTicket ticket(CurrentUser user, Instant expiresAt) {
        return new FileUploadTicket(
                user.ikalCompanyId(), "قائمة.png", "قائمة.png",
                "files/123e4567-e89b-12d3-a456-426614174000", "image/png", 1024,
                FilePurpose.MENU_IMAGE, user.userId(), expiresAt);
    }

    private void validPng(FileUploadTicket ticket) {
        when(contentReader.readPrivate(ticket.getStorageKey(), ticket.getSizeBytes()))
                .thenReturn(new byte[] {
                        (byte) 0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a
                });
    }

    private static CurrentUser user() {
        UUID companyId = UUID.randomUUID();
        return new CurrentUser(
                UUID.randomUUID(), companyId, "upload-user", Set.of("file.manage"), Set.of());
    }
}
