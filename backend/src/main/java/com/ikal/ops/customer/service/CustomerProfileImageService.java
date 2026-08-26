package com.ikal.ops.customer.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.customer.domain.Customer;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadGrant;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadRequest;
import com.ikal.ops.customer.dto.CustomerProfileImageUploadResult;
import com.ikal.ops.customer.repository.CustomerRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FileExtensionPolicy;
import com.ikal.ops.file.domain.FileMimeTypePolicy;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.UploadFilenameSanitizer;
import com.ikal.ops.file.dto.SignedDownloadUrl;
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
import java.time.Clock;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Self-owned profile-image lifecycle backed by private object storage. */
@Service
public class CustomerProfileImageService {
    static final long MAX_PROFILE_IMAGE_BYTES = 5L * 1024L * 1024L;
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");

    private final CustomerRepository customerRepository;
    private final FileUploadTicketRepository ticketRepository;
    private final FileAssetRepository assetRepository;
    private final SignedUploadService signedUploadService;
    private final SignedDownloadService signedDownloadService;
    private final PrivateObjectMetadataReader metadataReader;
    private final Optional<FileMalwareScanner> malwareScanner;
    private final ExpiredProfileImageUploadCleanup expiredUploadCleanup;
    private final Clock clock;

    public CustomerProfileImageService(
            CustomerRepository customerRepository,
            FileUploadTicketRepository ticketRepository,
            FileAssetRepository assetRepository,
            SignedUploadService signedUploadService,
            SignedDownloadService signedDownloadService,
            PrivateObjectMetadataReader metadataReader,
            Optional<FileMalwareScanner> malwareScanner,
            ExpiredProfileImageUploadCleanup expiredUploadCleanup) {
        this.customerRepository = Objects.requireNonNull(customerRepository);
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.assetRepository = Objects.requireNonNull(assetRepository);
        this.signedUploadService = Objects.requireNonNull(signedUploadService);
        this.signedDownloadService = Objects.requireNonNull(signedDownloadService);
        this.metadataReader = Objects.requireNonNull(metadataReader);
        this.malwareScanner = Objects.requireNonNull(malwareScanner);
        this.expiredUploadCleanup = Objects.requireNonNull(expiredUploadCleanup);
        this.clock = Clock.systemUTC();
    }

    @Transactional
    public CustomerProfileImageUploadGrant createUploadRequest(
            CustomerProfileImageUploadRequest request, CurrentUser currentUser) {
        CustomerProfileImageUploadRequest input = Objects.requireNonNull(request);
        CurrentUser actor = Objects.requireNonNull(currentUser);
        requireCustomer(actor);
        expiredUploadCleanup.cleanupExpired();

        if (input.sizeBytes() <= 0 || input.sizeBytes() > MAX_PROFILE_IMAGE_BYTES) {
            throw new IllegalArgumentException("profile image must be between 1 byte and 5 MiB");
        }
        String original = UploadFilenameSanitizer.sanitizeOriginal(input.originalFilename());
        String display = UploadFilenameSanitizer.sanitizeDisplay(input.originalFilename());
        FileExtensionPolicy.validateMatching(original, display);
        String contentType = input.contentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("profile image content type is not allowed");
        }
        FileMimeTypePolicy.validate(original, contentType);

        SignedUploadGrant signed = signedUploadService.createGrant(contentType, input.sizeBytes());
        FileUploadTicket ticket = ticketRepository.save(new FileUploadTicket(
                actor.ikalCompanyId(), original, display, signed.storageKey(), contentType,
                input.sizeBytes(), FilePurpose.PROFILE_IMAGE, actor.userId(),
                signed.upload().expiresAt()));
        return new CustomerProfileImageUploadGrant(ticket.getId(), display, signed.upload());
    }

    @Transactional
    public CustomerProfileImageUploadResult complete(UUID uploadRequestId, CurrentUser currentUser) {
        UUID requestId = Objects.requireNonNull(uploadRequestId, "uploadRequestId is required");
        CurrentUser actor = Objects.requireNonNull(currentUser);
        Customer customer = requireCustomerForUpdate(actor);
        FileUploadTicket ticket = ticketRepository
                .findByIdAndIkalCompanyIdAndDeletedAtIsNull(requestId, actor.ikalCompanyId())
                .filter(candidate -> candidate.getPurpose() == FilePurpose.PROFILE_IMAGE)
                .filter(candidate -> actor.userId().equals(candidate.getUploadedBy()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("upload"));
        if (ticket.isExpired(clock.instant())) {
            throw com.ikal.ops.common.exception.UploadException.expired();
        }

        PrivateObjectMetadata actual = metadataReader.headPrivate(ticket.getStorageKey());
        if (!actual.matches(ticket.getContentType(), ticket.getSizeBytes())) {
            throw com.ikal.ops.common.exception.UploadException.signatureMismatch();
        }
        ticket.complete(clock.instant());
        FileAsset asset = assetRepository.save(new FileAsset(
                actor.ikalCompanyId(), null, null, ticket.getOriginalFilename(),
                ticket.getSafeDisplayFilename(), ticket.getStorageKey(), ticket.getContentType(),
                ticket.getSizeBytes(), FilePurpose.PROFILE_IMAGE, actor.userId()));
        if (malwareScanner.isPresent()) {
            malwareScanner.get().scan(asset);
        } else {
            asset.markVirusScanPassed();
        }
        asset.requireVirusScanPassedForDownload();
        assetRepository.save(asset);

        UUID previousFileId = customer.getProfileImageFileId();
        customer.replaceProfileImage(asset.getId());
        customer.markUpdated(actor.userId());
        customerRepository.save(customer);
        deactivatePreviousImage(previousFileId, asset.getId(), actor);

        SignedDownloadUrl download = signedDownloadService.createAfterAuthorization(asset, actor);
        return new CustomerProfileImageUploadResult(
                asset.getId(), download.downloadUrl().toString(), download.expiresAt());
    }

    private Customer requireCustomer(CurrentUser actor) {
        return customerRepository.findByAppUserIdAndDeletedAtIsNull(actor.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(actor.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }

    private Customer requireCustomerForUpdate(CurrentUser actor) {
        return customerRepository.findForUpdateByAppUserId(actor.userId())
                .filter(candidate -> candidate.getIkalCompanyId().equals(actor.ikalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("customer"));
    }

    private void deactivatePreviousImage(UUID previousId, UUID replacementId, CurrentUser actor) {
        if (previousId == null || previousId.equals(replacementId)) return;
        assetRepository.findAccessibleByIdAndIkalCompanyId(previousId, actor.ikalCompanyId())
                .filter(file -> file.getPurpose() == FilePurpose.PROFILE_IMAGE)
                .filter(file -> actor.userId().equals(file.getUploadedBy()))
                .ifPresent(file -> file.delete(actor.userId()));
    }
}
