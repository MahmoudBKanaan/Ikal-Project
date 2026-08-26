package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.FileUploadTicketStatus;
import com.ikal.ops.file.integration.PrivateObjectStorage;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ExpiredProfileImageUploadCleanupTest {
    private static final Instant NOW = Instant.parse("2026-08-18T18:00:00Z");

    @Mock private FileUploadTicketRepository ticketRepository;
    @Mock private FileAssetRepository assetRepository;
    @Mock private PrivateObjectStorage objectStorage;

    @Test
    void abandonsExpiredPendingTicketsAndDeletesOrphanedObjects() {
        UUID userId = UUID.randomUUID();
        FileUploadTicket expired = new FileUploadTicket(
                UUID.randomUUID(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000010", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, userId, NOW.minusSeconds(1));
        when(ticketRepository.findByPurposeAndStatusAndExpiresAtLessThanEqualAndDeletedAtIsNull(
                FilePurpose.PROFILE_IMAGE, FileUploadTicketStatus.PENDING, NOW))
                .thenReturn(List.of(expired));
        when(assetRepository.findByStorageKey(expired.getStorageKey())).thenReturn(Optional.empty());

        int cleaned = cleanup().cleanupExpired();

        assertThat(cleaned).isEqualTo(1);
        assertThat(expired.isDeleted()).isTrue();
        assertThat(expired.getDeletedBy()).isEqualTo(userId);
        assertThat(expired.getStatus()).isEqualTo(FileUploadTicketStatus.PENDING);
        verify(objectStorage).deletePrivate(expired.getStorageKey());
        verify(ticketRepository).save(expired);
    }

    @Test
    void neverDeletesObjectsReferencedByAFileAsset() {
        FileUploadTicket expired = new FileUploadTicket(
                UUID.randomUUID(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000011", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, UUID.randomUUID(), NOW.minusSeconds(1));
        FileAsset asset = new FileAsset(
                expired.getIkalCompanyId(), null, null, "portrait.jpg", "portrait.jpg",
                expired.getStorageKey(), "image/jpeg", 1024, FilePurpose.PROFILE_IMAGE,
                expired.getUploadedBy());
        when(ticketRepository.findByPurposeAndStatusAndExpiresAtLessThanEqualAndDeletedAtIsNull(
                FilePurpose.PROFILE_IMAGE, FileUploadTicketStatus.PENDING, NOW))
                .thenReturn(List.of(expired));
        when(assetRepository.findByStorageKey(expired.getStorageKey())).thenReturn(Optional.of(asset));

        assertThat(cleanup().cleanupExpired()).isEqualTo(1);
        assertThat(expired.isDeleted()).isTrue();
        verify(objectStorage, never()).deletePrivate(expired.getStorageKey());
    }

    @Test
    void ignoresUnexpiredTickets() {
        FileUploadTicket live = new FileUploadTicket(
                UUID.randomUUID(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000012", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, UUID.randomUUID(), NOW.plusSeconds(60));

        assertThat(cleanup().cleanup(live, NOW)).isFalse();
        assertThat(live.isDeleted()).isFalse();
        verify(objectStorage, never()).deletePrivate(live.getStorageKey());
    }

    private ExpiredProfileImageUploadCleanup cleanup() {
        return new ExpiredProfileImageUploadCleanup(
                ticketRepository, assetRepository, objectStorage, Clock.fixed(NOW, ZoneOffset.UTC));
    }
}
