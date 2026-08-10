package com.ikal.ops.file.service;

import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FileExtensionPolicy;
import com.ikal.ops.file.domain.FileMimeTypePolicy;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.UploadFilenameSanitizer;
import com.ikal.ops.file.dto.ApplicantCvFileReceipt;
import com.ikal.ops.file.dto.ApplicantCvUploadGrant;
import com.ikal.ops.file.integration.PrivateObjectMetadata;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.integration.FileMalwareScanner;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** File-module integration for anonymous, private and scan-gated applicant CV uploads. */
@Service
public class ApplicantCvUploadService {
    private static final Set<String> CV_CONTENT_TYPES = Set.of(
            "application/pdf",
            "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
    private final SignedUploadService signedUploads;
    private final FileUploadTicketRepository tickets;
    private final FileAssetRepository assets;
    private final PrivateObjectMetadataReader metadataReader;
    private final FileUploadRateLimits rateLimits;
    private final java.util.Optional<FileMalwareScanner> malwareScanner;
    private final SecureRandom random;
    private final Clock clock;

    @Autowired
    public ApplicantCvUploadService(SignedUploadService signedUploads,
            FileUploadTicketRepository tickets, FileAssetRepository assets,
            PrivateObjectMetadataReader metadataReader, FileUploadRateLimits rateLimits,
            java.util.Optional<FileMalwareScanner> malwareScanner) {
        this(signedUploads, tickets, assets, metadataReader, rateLimits,
                malwareScanner, new SecureRandom(), Clock.systemUTC());
    }

    ApplicantCvUploadService(SignedUploadService signedUploads,
            FileUploadTicketRepository tickets, FileAssetRepository assets,
            PrivateObjectMetadataReader metadataReader, FileUploadRateLimits rateLimits,
            SecureRandom random, Clock clock) {
        this(signedUploads, tickets, assets, metadataReader, rateLimits,
                java.util.Optional.empty(), random, clock);
    }

    ApplicantCvUploadService(SignedUploadService signedUploads,
            FileUploadTicketRepository tickets, FileAssetRepository assets,
            PrivateObjectMetadataReader metadataReader, FileUploadRateLimits rateLimits,
            java.util.Optional<FileMalwareScanner> malwareScanner,
            SecureRandom random, Clock clock) {
        this.signedUploads = Objects.requireNonNull(signedUploads);
        this.tickets = Objects.requireNonNull(tickets);
        this.assets = Objects.requireNonNull(assets);
        this.metadataReader = Objects.requireNonNull(metadataReader);
        this.rateLimits = Objects.requireNonNull(rateLimits);
        this.malwareScanner = Objects.requireNonNull(malwareScanner);
        this.random = Objects.requireNonNull(random);
        this.clock = Objects.requireNonNull(clock);
    }

    @Transactional
    public ApplicantCvUploadGrant create(UUID ikalCompanyId, String originalFilename,
            String contentType, long sizeBytes, String clientIp) {
        Objects.requireNonNull(ikalCompanyId, "ikalCompanyId is required");
        rateLimits.applicantCv(clientIp);
        String original = UploadFilenameSanitizer.sanitizeOriginal(originalFilename);
        String display = UploadFilenameSanitizer.sanitizeDisplay(originalFilename);
        FileExtensionPolicy.validateMatching(original, display);
        String mime = Objects.requireNonNull(contentType, "contentType is required")
                .trim().toLowerCase(Locale.ROOT);
        FileMimeTypePolicy.validate(original, mime);
        if (!CV_CONTENT_TYPES.contains(mime)
                || !(original.toLowerCase(Locale.ROOT).endsWith(".pdf")
                || original.toLowerCase(Locale.ROOT).endsWith(".doc")
                || original.toLowerCase(Locale.ROOT).endsWith(".docx"))) {
            throw new IllegalArgumentException("applicant CV must be PDF, DOC, or DOCX");
        }
        SignedUploadGrant signed = signedUploads.createGrant(mime, sizeBytes);
        String token = newToken();
        FileUploadTicket ticket = new FileUploadTicket(ikalCompanyId, original, display,
                signed.storageKey(), mime, sizeBytes, FilePurpose.CV, null,
                signed.upload().expiresAt());
        ticket.bindPublicCompletionTokenHash(hash(token));
        ticket = tickets.save(ticket);
        return new ApplicantCvUploadGrant(ticket.getId(), token, display, signed.upload());
    }

    @Transactional
    public ApplicantCvFileReceipt complete(UUID uploadRequestId, String completionToken) {
        Objects.requireNonNull(uploadRequestId, "uploadRequestId is required");
        FileUploadTicket ticket = tickets.findByIdAndDeletedAtIsNull(uploadRequestId)
                .filter(candidate -> candidate.getPurpose() == FilePurpose.CV)
                .filter(candidate -> candidate.matchesPublicCompletionTokenHash(
                        hash(completionToken)))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("upload"));
        PrivateObjectMetadata actual = Objects.requireNonNull(
                metadataReader.headPrivate(ticket.getStorageKey()), "object metadata is required");
        if (actual.sizeBytes() != ticket.getSizeBytes()
                || !ticket.getContentType().equalsIgnoreCase(actual.contentType())) {
            throw UploadException.signatureMismatch();
        }
        ticket.complete(clock.instant());
        FileAsset asset = assets.save(new FileAsset(ticket.getIkalCompanyId(), null, null,
                ticket.getOriginalFilename(), ticket.getSafeDisplayFilename(), ticket.getStorageKey(),
                ticket.getContentType(), ticket.getSizeBytes(), FilePurpose.CV, null));
        malwareScanner.ifPresent(scanner -> scanner.scan(asset));
        return new ApplicantCvFileReceipt(asset.getId(), asset.getScanStatus(), asset.getStatus());
    }

    private String newToken() {
        byte[] value = new byte[32];
        random.nextBytes(value);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(value);
    }

    private static String hash(String value) {
        if (value == null || value.isBlank() || value.length() > 256) {
            return "invalid";
        }
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
