package com.ikal.ops.complaint.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.complaint.domain.Complaint;
import com.ikal.ops.complaint.domain.ComplaintAttachment;
import com.ikal.ops.complaint.dto.ComplaintAttachmentDtos;
import com.ikal.ops.complaint.repository.ComplaintAttachmentRepository;
import com.ikal.ops.complaint.repository.ComplaintRepository;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FileExtensionPolicy;
import com.ikal.ops.file.domain.FileMimeTypePolicy;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.UploadFilenameSanitizer;
import com.ikal.ops.file.integration.FileMalwareScanner;
import com.ikal.ops.file.integration.PrivateObjectMetadata;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.file.service.SignedUploadGrant;
import com.ikal.ops.file.service.SignedUploadService;
import com.ikal.ops.security.CurrentUser;
import java.time.Clock;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CustomerComplaintAttachmentService {
    static final int MAX_ATTACHMENTS = 3;
    static final long MAX_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf");

    private final CustomerRepository customers;
    private final ComplaintRepository complaints;
    private final ComplaintAttachmentRepository attachments;
    private final FileUploadTicketRepository tickets;
    private final FileAssetRepository files;
    private final SignedUploadService signedUploads;
    private final PrivateObjectMetadataReader metadataReader;
    private final Optional<FileMalwareScanner> malwareScanner;
    private final Clock clock = Clock.systemUTC();

    public CustomerComplaintAttachmentService(
            CustomerRepository customers, ComplaintRepository complaints,
            ComplaintAttachmentRepository attachments, FileUploadTicketRepository tickets,
            FileAssetRepository files, SignedUploadService signedUploads,
            PrivateObjectMetadataReader metadataReader,
            Optional<FileMalwareScanner> malwareScanner) {
        this.customers = Objects.requireNonNull(customers);
        this.complaints = Objects.requireNonNull(complaints);
        this.attachments = Objects.requireNonNull(attachments);
        this.tickets = Objects.requireNonNull(tickets);
        this.files = Objects.requireNonNull(files);
        this.signedUploads = Objects.requireNonNull(signedUploads);
        this.metadataReader = Objects.requireNonNull(metadataReader);
        this.malwareScanner = Objects.requireNonNull(malwareScanner);
    }

    @Transactional
    public ComplaintAttachmentDtos.UploadGrant requestUpload(
            ComplaintAttachmentDtos.UploadRequest request, CurrentUser actor) {
        requireCustomer(actor);
        if (request.sizeBytes() <= 0 || request.sizeBytes() > MAX_BYTES) {
            throw new IllegalArgumentException("attachment must be between 1 byte and 10 MiB");
        }
        String original = UploadFilenameSanitizer.sanitizeOriginal(request.originalFilename());
        String display = UploadFilenameSanitizer.sanitizeDisplay(request.originalFilename());
        FileExtensionPolicy.validateMatching(original, display);
        String contentType = request.contentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("attachment content type is not allowed");
        }
        FileMimeTypePolicy.validate(original, contentType);
        SignedUploadGrant signed = signedUploads.createGrant(contentType, request.sizeBytes());
        FileUploadTicket ticket = tickets.save(new FileUploadTicket(
                actor.ikalCompanyId(), original, display, signed.storageKey(), contentType,
                request.sizeBytes(), FilePurpose.COMPLAINT_ATTACHMENT, actor.userId(),
                signed.upload().expiresAt()));
        return new ComplaintAttachmentDtos.UploadGrant(ticket.getId(), display, signed.upload());
    }

    @Transactional
    public ComplaintAttachmentDtos.UploadResult completeUpload(UUID requestId, CurrentUser actor) {
        requireCustomer(actor);
        FileUploadTicket ticket = tickets
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(requestId, actor.ikalCompanyId())
                .filter(value -> value.getPurpose() == FilePurpose.COMPLAINT_ATTACHMENT)
                .filter(value -> actor.userId().equals(value.getUploadedBy()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("upload"));
        PrivateObjectMetadata actual = metadataReader.headPrivate(ticket.getStorageKey());
        if (actual.sizeBytes() != ticket.getSizeBytes()
                || !ticket.getContentType().equalsIgnoreCase(actual.contentType())) {
            throw com.ikal.ops.common.exception.UploadException.signatureMismatch();
        }
        ticket.complete(clock.instant());
        FileAsset file = files.save(new FileAsset(
                actor.ikalCompanyId(), null, null, ticket.getOriginalFilename(),
                ticket.getSafeDisplayFilename(), ticket.getStorageKey(), ticket.getContentType(),
                ticket.getSizeBytes(), FilePurpose.COMPLAINT_ATTACHMENT, actor.userId()));
        malwareScanner.ifPresent(scanner -> scanner.scan(file));
        file.requireVirusScanPassedForDownload();
        files.save(file);
        return new ComplaintAttachmentDtos.UploadResult(file.getId(), file.getSafeDisplayFilename());
    }

    @Transactional
    public ComplaintAttachmentDtos.AttachmentResponse attach(
            UUID complaintId, ComplaintAttachmentDtos.AttachRequest request, CurrentUser actor) {
        Customer customer = requireCustomer(actor);
        Complaint complaint = complaints.findByIdAndDeletedAtIsNull(complaintId)
                .filter(value -> value.belongsToCustomer(customer.getId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("complaint"));
        if (attachments.countByComplaintId(complaintId) >= MAX_ATTACHMENTS) {
            throw new IllegalArgumentException("a complaint may have at most 3 attachments");
        }
        UUID fileId = Objects.requireNonNull(request.fileAssetId(), "fileAssetId is required");
        FileAsset file = files.findAccessibleByIdAndIkalCompanyId(fileId, actor.ikalCompanyId())
                .filter(value -> value.getPurpose() == FilePurpose.COMPLAINT_ATTACHMENT)
                .filter(value -> actor.userId().equals(value.getUploadedBy()))
                .filter(FileAsset::hasPassedVirusScan)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
        if (attachments.existsByFileAssetId(fileId)) {
            throw new IllegalArgumentException("attachment has already been used");
        }
        ComplaintAttachment saved = attachments.save(new ComplaintAttachment(complaintId, fileId));
        return ComplaintAttachmentDtos.AttachmentResponse.from(saved, file);
    }

    private Customer requireCustomer(CurrentUser actor) {
        return customers.findByAppUserIdAndDeletedAtIsNull(actor.userId())
                .filter(value -> value.getIkalCompanyId().equals(actor.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }
}
