package com.ikal.ops.file.service;

import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.FileUploadTicket;
import com.ikal.ops.file.domain.FileUploadTicketStatus;
import com.ikal.ops.file.integration.PrivateObjectStorage;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.file.repository.FileUploadTicketRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Abandons expired PENDING profile-image tickets and deletes only unpublished objects. */
@Service
public class ExpiredProfileImageUploadCleanup {
    private static final Logger log = LoggerFactory.getLogger(ExpiredProfileImageUploadCleanup.class);

    private final FileUploadTicketRepository ticketRepository;
    private final FileAssetRepository assetRepository;
    private final PrivateObjectStorage objectStorage;
    private final Clock clock;

    @Autowired
    public ExpiredProfileImageUploadCleanup(
            FileUploadTicketRepository ticketRepository,
            FileAssetRepository assetRepository,
            PrivateObjectStorage objectStorage) {
        this(ticketRepository, assetRepository, objectStorage, Clock.systemUTC());
    }

    ExpiredProfileImageUploadCleanup(
            FileUploadTicketRepository ticketRepository,
            FileAssetRepository assetRepository,
            PrivateObjectStorage objectStorage,
            Clock clock) {
        this.ticketRepository = Objects.requireNonNull(ticketRepository);
        this.assetRepository = Objects.requireNonNull(assetRepository);
        this.objectStorage = Objects.requireNonNull(objectStorage);
        this.clock = Objects.requireNonNull(clock);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int cleanupExpired() {
        Instant now = clock.instant();
        int cleaned = 0;
        for (FileUploadTicket ticket : ticketRepository
                .findByPurposeAndStatusAndExpiresAtLessThanEqualAndDeletedAtIsNull(
                        FilePurpose.PROFILE_IMAGE, FileUploadTicketStatus.PENDING, now)) {
            if (cleanup(ticket, now)) {
                cleaned++;
            }
        }
        if (cleaned > 0) {
            log.info("Abandoned {} expired pending profile-image upload tickets", cleaned);
        }
        return cleaned;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean cleanup(FileUploadTicket ticket, Instant now) {
        FileUploadTicket pending = Objects.requireNonNull(ticket, "ticket is required");
        if (pending.getPurpose() != FilePurpose.PROFILE_IMAGE
                || pending.getStatus() != FileUploadTicketStatus.PENDING
                || pending.isDeleted()
                || !pending.isExpired(now)) {
            return false;
        }
        UUID actorId = pending.getUploadedBy() != null
                ? pending.getUploadedBy()
                : pending.getIkalCompanyId();
        pending.abandon(actorId);
        ticketRepository.save(pending);
        deleteOrphanedObject(pending.getStorageKey());
        return true;
    }

    private void deleteOrphanedObject(String storageKey) {
        if (assetRepository.findByStorageKey(storageKey).isPresent()) {
            return;
        }
        try {
            objectStorage.deletePrivate(storageKey);
        } catch (RuntimeException exception) {
            log.warn("Expired profile-image object cleanup failed");
        }
    }
}
