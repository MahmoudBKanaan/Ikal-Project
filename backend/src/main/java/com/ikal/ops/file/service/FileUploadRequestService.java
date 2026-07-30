package com.ikal.ops.file.service;

import com.ikal.ops.file.domain.FileExtensionPolicy;
import com.ikal.ops.file.domain.FileMimeTypePolicy;
import com.ikal.ops.file.domain.UploadFilenameSanitizer;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.dto.CreateUploadRequest;
import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.dto.UploadRequestResponse;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Locale;
import java.util.Objects;
import org.springframework.stereotype.Service;

/** Validates upload metadata and issues an optional private direct-upload target. */
@Service
public class FileUploadRequestService {
    private final SignedUploadService signedUploadService;
    private final PermissionService permissionService;
    private final FileUploadTicketRepository ticketRepository;

    public FileUploadRequestService(
            SignedUploadService signedUploadService,
            PermissionService permissionService,
            FileUploadTicketRepository ticketRepository) {
        this.signedUploadService = Objects.requireNonNull(
                signedUploadService, "signedUploadService is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.ticketRepository = Objects.requireNonNull(ticketRepository, "ticketRepository is required");
    }

    public UploadRequestResponse create(CreateUploadRequest request, CurrentUser currentUser) {
        Objects.requireNonNull(request, "request is required");
        CurrentUser actor = Objects.requireNonNull(currentUser, "currentUser is required");
        permissionService.require(
                actor, "file.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));

        String originalFilename = UploadFilenameSanitizer.sanitizeOriginal(request.originalFilename());
        String safeDisplayFilename = UploadFilenameSanitizer.sanitizeDisplay(request.originalFilename());
        FileExtensionPolicy.validateMatching(originalFilename, safeDisplayFilename);
        String contentType = normalizeContentType(request.contentType());
        FileMimeTypePolicy.validate(originalFilename, contentType);
        SignedUploadGrant grant = signedUploadService.createGrant(contentType, request.sizeBytes());
        FileUploadTicket ticket = ticketRepository.save(new FileUploadTicket(
                actor.ikalCompanyId(), originalFilename, safeDisplayFilename,
                grant.storageKey(), contentType, request.sizeBytes(),
                Objects.requireNonNull(request.purpose(), "purpose is required"),
                actor.userId(), grant.upload().expiresAt()));
        return new UploadRequestResponse(
                ticket.getId(),
                safeDisplayFilename,
                request.purpose(),
                grant.upload());
    }

    private static String normalizeContentType(String contentType) {
        if (contentType == null) {
            throw new IllegalArgumentException("contentType is required");
        }
        return contentType.trim().toLowerCase(Locale.ROOT);
    }
}
