package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
                signedDownloadService, metadataReader, Optional.of(cleanScanner));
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
}
