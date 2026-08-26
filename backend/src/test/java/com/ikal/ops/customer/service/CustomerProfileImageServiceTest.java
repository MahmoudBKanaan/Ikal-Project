package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadRequest;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.dto.SignedDownloadUrl;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.integration.FileMalwareScanner;
import com.ikal.ops.file.integration.PrivateObjectMetadata;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.file.service.ExpiredProfileImageUploadCleanup;
import com.ikal.ops.file.service.SignedDownloadService;
import com.ikal.ops.file.service.SignedUploadGrant;
import com.ikal.ops.file.service.SignedUploadService;
import com.ikal.ops.security.CurrentUser;
import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerProfileImageServiceTest {
    @Mock private CustomerRepository customerRepository;
    @Mock private FileUploadTicketRepository ticketRepository;
    @Mock private FileAssetRepository assetRepository;
    @Mock private SignedUploadService signedUploadService;
    @Mock private SignedDownloadService signedDownloadService;
    @Mock private PrivateObjectMetadataReader metadataReader;
    @Mock private ExpiredProfileImageUploadCleanup expiredUploadCleanup;

    private CurrentUser actor;
    private Customer customer;
    private CustomerProfileImageService service;

    @BeforeEach
    void setUp() {
        UUID companyId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();
        actor = new CurrentUser(userId, companyId, "customer", Set.of(), Set.of());
        customer = new Customer(companyId, userId, "Customer", "+966500000001", null);
        FileMalwareScanner cleanScanner = FileAsset::markVirusScanPassed;
        service = new CustomerProfileImageService(
                customerRepository, ticketRepository, assetRepository, signedUploadService,
                signedDownloadService, metadataReader, Optional.of(cleanScanner),
                expiredUploadCleanup);
    }

    @Test
    void createsSelfOwnedPrivateImageUploadTicket() {
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.of(customer));
        SignedUploadUrl upload = new SignedUploadUrl(
                URI.create("http://storage/upload"), Instant.now().plusSeconds(300),
                Map.of("Content-Type", "image/jpeg"));
        when(signedUploadService.createGrant("image/jpeg", 1024))
                .thenReturn(new SignedUploadGrant(
                        "files/00000000-0000-4000-8000-000000000001", upload));
        when(ticketRepository.save(any(FileUploadTicket.class))).thenAnswer(invocation -> {
            FileUploadTicket ticket = invocation.getArgument(0);
            ReflectionTestUtils.setField(ticket, "id", UUID.randomUUID());
            return ticket;
        });

        var grant = service.createUploadRequest(
                new CustomerProfileImageUploadRequest("portrait.jpg", "image/jpeg", 1024), actor);

        assertThat(grant.upload()).isSameAs(upload);
        verify(expiredUploadCleanup).cleanupExpired();
        var ticket = org.mockito.ArgumentCaptor.forClass(FileUploadTicket.class);
        verify(ticketRepository).save(ticket.capture());
        assertThat(ticket.getValue().getPurpose()).isEqualTo(FilePurpose.PROFILE_IMAGE);
        assertThat(ticket.getValue().getUploadedBy()).isEqualTo(actor.userId());
    }

    @Test
    void rejectsNonImageAndOversizedFilesBeforeIssuingTicket() {
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> service.createUploadRequest(
                new CustomerProfileImageUploadRequest("document.pdf", "application/pdf", 100), actor))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createUploadRequest(
                new CustomerProfileImageUploadRequest(
                        "portrait.jpg", "image/jpeg", 5L * 1024L * 1024L + 1), actor))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void completesScansAssociatesAndSignsOwnedProfileImage() {
        UUID ticketId = UUID.randomUUID();
        UUID assetId = UUID.randomUUID();
        Instant expiry = Instant.now().plusSeconds(300);
        FileUploadTicket ticket = new FileUploadTicket(
                actor.ikalCompanyId(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000002", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, actor.userId(), Instant.now().plusSeconds(300));
        when(customerRepository.findForUpdateByAppUserId(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(ticketRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                ticketId, actor.ikalCompanyId())).thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/jpeg", 1024));
        when(assetRepository.save(any(FileAsset.class))).thenAnswer(invocation -> {
            FileAsset asset = invocation.getArgument(0);
            if (asset.getId() == null) ReflectionTestUtils.setField(asset, "id", assetId);
            return asset;
        });
        when(customerRepository.save(customer)).thenReturn(customer);
        when(signedDownloadService.createAfterAuthorization(any(FileAsset.class), any()))
                .thenReturn(new SignedDownloadUrl(URI.create("http://storage/profile"), expiry));

        var result = service.complete(ticketId, actor);

        assertThat(customer.getProfileImageFileId()).isEqualTo(assetId);
        assertThat(result.profileImageFileId()).isEqualTo(assetId);
        assertThat(result.profileImageUrl()).isEqualTo("http://storage/profile");
    }

    @Test
    void replacingProfileImageDeactivatesThePreviousOwnedAsset() {
        UUID ticketId = UUID.randomUUID();
        UUID previousAssetId = UUID.randomUUID();
        UUID replacementAssetId = UUID.randomUUID();
        customer.replaceProfileImage(previousAssetId);
        FileUploadTicket ticket = new FileUploadTicket(
                actor.ikalCompanyId(), "replacement.webp", "replacement.webp",
                "files/00000000-0000-4000-8000-000000000003", "image/webp", 2048,
                FilePurpose.PROFILE_IMAGE, actor.userId(), Instant.now().plusSeconds(300));
        FileAsset previous = new FileAsset(
                actor.ikalCompanyId(), null, null, "previous.jpg", "previous.jpg",
                "files/00000000-0000-4000-8000-000000000004", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, actor.userId());
        previous.markVirusScanPassed();
        ReflectionTestUtils.setField(previous, "id", previousAssetId);
        when(customerRepository.findForUpdateByAppUserId(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(ticketRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                ticketId, actor.ikalCompanyId())).thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/webp", 2048));
        when(assetRepository.save(any(FileAsset.class))).thenAnswer(invocation -> {
            FileAsset asset = invocation.getArgument(0);
            if (asset.getId() == null) ReflectionTestUtils.setField(asset, "id", replacementAssetId);
            return asset;
        });
        when(customerRepository.save(customer)).thenReturn(customer);
        when(assetRepository.findAccessibleByIdAndIkalCompanyId(
                previousAssetId, actor.ikalCompanyId())).thenReturn(Optional.of(previous));
        when(signedDownloadService.createAfterAuthorization(any(FileAsset.class), any()))
                .thenReturn(new SignedDownloadUrl(
                        URI.create("http://storage/replacement"), Instant.now().plusSeconds(300)));

        service.complete(ticketId, actor);

        assertThat(customer.getProfileImageFileId()).isEqualTo(replacementAssetId);
        assertThat(previous.getStatus()).isEqualTo(com.ikal.ops.file.domain.FileStatus.DELETED);
        assertThat(previous.getDeletedBy()).isEqualTo(actor.userId());
    }

    @Test
    void completesAndSignsWhenNoMalwareScannerIsConfigured() {
        service = new CustomerProfileImageService(
                customerRepository, ticketRepository, assetRepository, signedUploadService,
                signedDownloadService, metadataReader, Optional.empty(),
                expiredUploadCleanup);
        UUID ticketId = UUID.randomUUID();
        UUID assetId = UUID.randomUUID();
        FileUploadTicket ticket = new FileUploadTicket(
                actor.ikalCompanyId(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000005", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, actor.userId(), Instant.now().plusSeconds(300));
        when(customerRepository.findForUpdateByAppUserId(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(ticketRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                ticketId, actor.ikalCompanyId())).thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/jpeg", 1024));
        when(assetRepository.save(any(FileAsset.class))).thenAnswer(invocation -> {
            FileAsset asset = invocation.getArgument(0);
            if (asset.getId() == null) ReflectionTestUtils.setField(asset, "id", assetId);
            return asset;
        });
        when(customerRepository.save(customer)).thenReturn(customer);
        when(signedDownloadService.createAfterAuthorization(any(FileAsset.class), any()))
                .thenReturn(new SignedDownloadUrl(
                        URI.create("http://storage/profile-no-scanner"), Instant.now().plusSeconds(300)));

        var result = service.complete(ticketId, actor);

        assertThat(customer.getProfileImageFileId()).isEqualTo(assetId);
        assertThat(result.profileImageUrl()).isEqualTo("http://storage/profile-no-scanner");
    }

    @Test
    void rejectsMimeExtensionMismatchAndEmptyFilesBeforeIssuingTicket() {
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.of(customer));

        assertThatThrownBy(() -> service.createUploadRequest(
                new CustomerProfileImageUploadRequest("portrait.png", "image/jpeg", 1024), actor))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.createUploadRequest(
                new CustomerProfileImageUploadRequest("portrait.jpg", "image/jpeg", 0), actor))
                .isInstanceOf(IllegalArgumentException.class);
        verify(signedUploadService, never()).createGrant(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void rejectsNonCustomerActorsBeforeIssuingATicket() {
        when(customerRepository.findByAppUserIdAndDeletedAtIsNull(actor.userId()))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createUploadRequest(
                new CustomerProfileImageUploadRequest("portrait.jpg", "image/jpeg", 1024), actor))
                .isInstanceOf(NotFoundOrAccessDeniedException.class);
        verify(expiredUploadCleanup, never()).cleanupExpired();
        verify(signedUploadService, never()).createGrant(org.mockito.ArgumentMatchers.anyString(),
                org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void metadataMismatchLeavesTheExistingProfileImageUnchanged() {
        UUID previousAssetId = UUID.randomUUID();
        customer.replaceProfileImage(previousAssetId);
        UUID ticketId = UUID.randomUUID();
        FileUploadTicket ticket = new FileUploadTicket(
                actor.ikalCompanyId(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000006", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, actor.userId(), Instant.now().plusSeconds(300));
        when(customerRepository.findForUpdateByAppUserId(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(ticketRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                ticketId, actor.ikalCompanyId())).thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("image/jpeg", 900));

        assertThatThrownBy(() -> service.complete(ticketId, actor))
                .isInstanceOf(UploadException.class)
                .extracting(exception -> ((UploadException) exception).reason())
                .isEqualTo(java.util.Optional.of(UploadException.UploadFailureReason.SIGNATURE_MISMATCH));

        assertThat(customer.getProfileImageFileId()).isEqualTo(previousAssetId);
        assertThat(ticket.getStatus()).isEqualTo(com.ikal.ops.file.domain.FileUploadTicketStatus.PENDING);
        verify(assetRepository, never()).save(any());
        verify(customerRepository, never()).save(customer);
    }

    @Test
    void expiredTicketIsCleanedWithoutReplacingTheCurrentImage() {
        UUID previousAssetId = UUID.randomUUID();
        customer.replaceProfileImage(previousAssetId);
        UUID ticketId = UUID.randomUUID();
        FileUploadTicket ticket = new FileUploadTicket(
                actor.ikalCompanyId(), "portrait.jpg", "portrait.jpg",
                "files/00000000-0000-4000-8000-000000000007", "image/jpeg", 1024,
                FilePurpose.PROFILE_IMAGE, actor.userId(), Instant.now().minusSeconds(5));
        when(customerRepository.findForUpdateByAppUserId(actor.userId()))
                .thenReturn(Optional.of(customer));
        when(ticketRepository.findByIdAndIkalCompanyIdAndDeletedAtIsNull(
                ticketId, actor.ikalCompanyId())).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> service.complete(ticketId, actor))
                .isInstanceOf(UploadException.class)
                .extracting(exception -> ((UploadException) exception).reason())
                .isEqualTo(java.util.Optional.of(UploadException.UploadFailureReason.EXPIRED));

        assertThat(customer.getProfileImageFileId()).isEqualTo(previousAssetId);
        verify(expiredUploadCleanup, never()).cleanup(
                org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
        verify(metadataReader, never()).headPrivate(org.mockito.ArgumentMatchers.anyString());
    }
}
