package com.ikal.ops.file.service;

import com.ikal.ops.common.exception.UploadException;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.dto.FileAssetResponse;
import com.ikal.ops.file.integration.PrivateObjectMetadata;
import com.ikal.ops.file.integration.PrivateObjectMetadataReader;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.integration.FileMalwareScanner;
import com.ikal.ops.file.validation.FileSignatureValidator;
import com.ikal.ops.file.mapper.FileAssetMapper;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FileUploadCompletionService {
    private final FileUploadTicketRepository ticketRepository;
    private final FileAssetRepository assetRepository;
    private final PrivateObjectMetadataReader metadataReader;
    private final PrivateObjectContentReader contentReader;
    private final FileSignatureValidator signatureValidator;
    private final FileAssetMapper mapper;
    private final PermissionService permissionService;
    private final java.util.Optional<FileMalwareScanner> malwareScanner;
    private final Clock clock;

    @Autowired
    public FileUploadCompletionService(
            FileUploadTicketRepository ticketRepository,
            FileAssetRepository assetRepository,
            PrivateObjectMetadataReader metadataReader,
            PrivateObjectContentReader contentReader,
            FileSignatureValidator signatureValidator,
            FileAssetMapper mapper,
            PermissionService permissionService,
            java.util.Optional<FileMalwareScanner> malwareScanner) {
        this(ticketRepository, assetRepository, metadataReader, contentReader,
                signatureValidator, mapper, permissionService, malwareScanner, Clock.systemUTC());
    }

    FileUploadCompletionService(
            FileUploadTicketRepository ticketRepository,
            FileAssetRepository assetRepository,
            PrivateObjectMetadataReader metadataReader,
            PrivateObjectContentReader contentReader,
            FileSignatureValidator signatureValidator,
            FileAssetMapper mapper,
            PermissionService permissionService,
            Clock clock) {
        this(ticketRepository, assetRepository, metadataReader, contentReader,
                signatureValidator, mapper, permissionService, java.util.Optional.empty(), clock);
    }

    FileUploadCompletionService(
            FileUploadTicketRepository ticketRepository,
            FileAssetRepository assetRepository,
            PrivateObjectMetadataReader metadataReader,
            PrivateObjectContentReader contentReader,
            FileSignatureValidator signatureValidator,
            FileAssetMapper mapper,
            PermissionService permissionService,
            java.util.Optional<FileMalwareScanner> malwareScanner,
            Clock clock) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.assetRepository = Objects.requireNonNull(assetRepository);
        this.metadataReader = Objects.requireNonNull(metadataReader);
        this.contentReader = Objects.requireNonNull(contentReader);
        this.signatureValidator = Objects.requireNonNull(signatureValidator);
        this.mapper = Objects.requireNonNull(mapper);
        this.permissionService = Objects.requireNonNull(permissionService);
        this.malwareScanner = Objects.requireNonNull(malwareScanner);
        this.clock = Objects.requireNonNull(clock);
    }

    @Transactional
    public FileAssetResponse complete(UUID uploadRequestId, CurrentUser currentUser) {
        Objects.requireNonNull(uploadRequestId, "uploadRequestId is required");
        CurrentUser actor = Objects.requireNonNull(currentUser, "currentUser is required");
        permissionService.require(
                actor, "file.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
        FileUploadTicket ticket = ticketRepository
                .findByIdAndIkalCompanyId(uploadRequestId, actor.ikalCompanyId())
                .orElseThrow(() -> new AccessDeniedException("Upload request not found or inaccessible"));
        PrivateObjectMetadata actual = Objects.requireNonNull(
                metadataReader.headPrivate(ticket.getStorageKey()), "object metadata is required");
        if (actual.sizeBytes() != ticket.getSizeBytes()
                || !ticket.getContentType().equalsIgnoreCase(actual.contentType())) {
            throw UploadException.signatureMismatch();
        }
        byte[] content = Objects.requireNonNull(
                contentReader.readPrivate(ticket.getStorageKey(), ticket.getSizeBytes()),
                "object content is required");
        signatureValidator.validate(content, ticket.getContentType());
        ticket.complete(clock.instant());
        FileAsset asset = assetRepository.save(new FileAsset(
                ticket.getIkalCompanyId(), null, null,
                ticket.getOriginalFilename(), ticket.getSafeDisplayFilename(), ticket.getStorageKey(),
                ticket.getContentType(), ticket.getSizeBytes(), ticket.getPurpose(), ticket.getUploadedBy()));
        malwareScanner.ifPresent(scanner -> scanner.scan(asset));
        return mapper.toResponse(asset);
    }
}
