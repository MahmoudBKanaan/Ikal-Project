package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileScanStatus;
import com.ikal.ops.file.domain.FileStatus;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.dto.ApplicantCvFileReceipt;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.integration.PrivateObjectMetadata;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import java.lang.reflect.Field;
import java.net.URI;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class ApplicantCvUploadServiceTest {
    @Mock private SignedUploadService signedUploads;
    @Mock private FileUploadTicketRepository tickets;
    @Mock private FileAssetRepository assets;
    @Mock private PrivateObjectMetadataReader metadataReader;
    @Mock private FileUploadRateLimits rateLimits;
    private ApplicantCvUploadService service;

    @BeforeEach
    void setUp() {
        service = new ApplicantCvUploadService(signedUploads, tickets, assets, metadataReader,
                rateLimits, new SecureRandom(),
                Clock.fixed(Instant.parse("2026-07-14T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void createsPrivateCvTicketAndCompletesIntoScanPendingFileAsset() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        UUID fileId = UUID.randomUUID();
        SignedUploadUrl url = new SignedUploadUrl(URI.create("https://storage.example/private-put"),
                Instant.parse("2026-07-14T12:05:00Z"),
                Map.of("Content-Type", "application/pdf", "Content-Length", "1024"));
        when(signedUploads.createGrant("application/pdf", 1024))
                .thenReturn(new SignedUploadGrant(OpaqueStorageKey.generate(), url));
        when(tickets.save(any(FileUploadTicket.class))).thenAnswer(invocation -> {
            FileUploadTicket ticket = invocation.getArgument(0);
            setId(ticket, ticketId);
            return ticket;
        });

        ApplicantCvUploadGrant grant = service.create(companyId, "candidate.pdf",
                "APPLICATION/PDF", 1024, "203.0.113.10");

        verify(rateLimits).applicantCv("203.0.113.10");
        assertThat(grant.uploadRequestId()).isEqualTo(ticketId);
        assertThat(grant.completionToken()).isNotBlank().doesNotContain("=");
        assertThat(grant.safeDisplayFilename()).isEqualTo("candidate.pdf");
        ArgumentCaptor<FileUploadTicket> captured = ArgumentCaptor.forClass(FileUploadTicket.class);
        verify(tickets).save(captured.capture());
        FileUploadTicket ticket = captured.getValue();
        assertThat(ticket.getPurpose()).isEqualTo(FilePurpose.CV);
        assertThat(ticket.getUploadedBy()).isNull();
        assertThat(ticket.getPublicCompletionTokenHash())
                .matches("[a-f0-9]{64}")
                .doesNotContain(grant.completionToken());

        when(tickets.findByIdAndDeletedAtIsNull(ticketId)).thenReturn(Optional.of(ticket));
        when(metadataReader.headPrivate(ticket.getStorageKey()))
                .thenReturn(new PrivateObjectMetadata("application/pdf", 1024));
        when(assets.save(any(FileAsset.class))).thenAnswer(invocation -> {
            FileAsset asset = invocation.getArgument(0);
            setId(asset, fileId);
            return asset;
        });

        ApplicantCvFileReceipt receipt = service.complete(ticketId, grant.completionToken());

        assertThat(receipt).isEqualTo(new ApplicantCvFileReceipt(
                fileId, FileScanStatus.PENDING, FileStatus.PENDING));
        ArgumentCaptor<FileAsset> asset = ArgumentCaptor.forClass(FileAsset.class);
        verify(assets).save(asset.capture());
        assertThat(asset.getValue().getPurpose()).isEqualTo(FilePurpose.CV);
        assertThat(asset.getValue().getIkalCompanyId()).isEqualTo(companyId);
        assertThat(asset.getValue().getUploadedBy()).isNull();
        assertThat(asset.getValue().hasPassedVirusScan()).isFalse();
    }

    @Test
    void preservesArabicCvFilenameInDisplayAndTicketMetadataWithoutUsingItAsStorageKey()
            throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        String originalFilename = "  السيرة الذاتية - محمد العتيبي ٢٠٢٦.pdf  ";
        String sanitizedFilename = "السيرة الذاتية - محمد العتيبي ٢٠٢٦.pdf";
        String opaqueStorageKey = OpaqueStorageKey.generate();
        SignedUploadUrl url = new SignedUploadUrl(
                URI.create("https://storage.example/private-put"),
                Instant.parse("2026-07-14T12:05:00Z"),
                Map.of("Content-Type", "application/pdf", "Content-Length", "2048"));
        when(signedUploads.createGrant("application/pdf", 2048))
                .thenReturn(new SignedUploadGrant(opaqueStorageKey, url));
        when(tickets.save(any(FileUploadTicket.class))).thenAnswer(invocation -> {
            FileUploadTicket ticket = invocation.getArgument(0);
            setId(ticket, ticketId);
            return ticket;
        });

        ApplicantCvUploadGrant grant = service.create(
                companyId,
                originalFilename,
                "application/pdf",
                2048,
                "203.0.113.20");

        ArgumentCaptor<FileUploadTicket> captured = ArgumentCaptor.forClass(FileUploadTicket.class);
        verify(tickets).save(captured.capture());
        FileUploadTicket ticket = captured.getValue();
        assertThat(grant.safeDisplayFilename()).isEqualTo(sanitizedFilename);
        assertThat(ticket.getOriginalFilename()).isEqualTo(sanitizedFilename);
        assertThat(ticket.getSafeDisplayFilename()).isEqualTo(sanitizedFilename);
        assertThat(ticket.getStorageKey())
                .isEqualTo(opaqueStorageKey)
                .doesNotContain("السيرة", "محمد", ".pdf");
    }

    @Test
    void rejectsInvalidCompletionCapabilityBeforeReadingPrivateObject() throws Exception {
        FileUploadTicket ticket = new FileUploadTicket(UUID.randomUUID(), "candidate.pdf",
                "candidate.pdf", OpaqueStorageKey.generate(), "application/pdf", 1024,
                FilePurpose.CV, null, Instant.parse("2026-07-14T12:05:00Z"));
        ticket.bindPublicCompletionTokenHash("a".repeat(64));
        UUID id = UUID.randomUUID();
        when(tickets.findByIdAndDeletedAtIsNull(id)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> service.complete(id, "wrong-token"))
                .isInstanceOf(NotFoundOrAccessDeniedException.class)
                .hasMessage("upload.not_found_or_access_denied");

        verify(metadataReader, never()).headPrivate(any());
        verify(assets, never()).save(any());
    }

    @Test
    void rejectsNonDocumentPurposeContentBeforeIssuingSignedUpload() {
        assertThatThrownBy(() -> service.create(UUID.randomUUID(), "portrait.jpg",
                "image/jpeg", 1024, "203.0.113.10"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("applicant CV must be PDF, DOC, or DOCX");

        verify(rateLimits).applicantCv("203.0.113.10");
        verify(signedUploads, never()).createGrant(any(), org.mockito.ArgumentMatchers.anyLong());
    }

    private static void setId(BaseEntity entity, UUID id) throws Exception {
        Field field = BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
