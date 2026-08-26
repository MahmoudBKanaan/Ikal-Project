package com.ikal.ops.accounting.service;

import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.domain.OpaqueStorageKey;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.integration.PrivateObjectStorage;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.zatca.signing.SimulatorInvoiceSigner;
import java.io.ByteArrayInputStream;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class InvoiceArtifactStore {
    private static final long MAX_BYTES = 8 * 1024 * 1024;

    private final FileAssetRepository files;
    private final ObjectProvider<PrivateObjectStorage> storage;
    private final ObjectProvider<PrivateObjectContentReader> readers;

    public InvoiceArtifactStore(
            FileAssetRepository files,
            ObjectProvider<PrivateObjectStorage> storage,
            ObjectProvider<PrivateObjectContentReader> readers) {
        this.files = Objects.requireNonNull(files, "files is required");
        this.storage = storage;
        this.readers = readers;
    }

    public FileAsset store(
            UUID companyId, UUID legalEntityId, UUID brandId, UUID actorId,
            FilePurpose purpose, String filename, String contentType, byte[] content) {
        String digest = SimulatorInvoiceSigner.sha256Hex(content);
        String key = OpaqueStorageKey.generate();
        PrivateObjectStorage objectStorage = storage.getIfAvailable();
        if (objectStorage != null) {
            objectStorage.storePrivate(key, contentType, content.length,
                    new ByteArrayInputStream(content));
        }
        FileAsset asset = FileAsset.trustedGenerated(
                companyId, legalEntityId, brandId, filename, filename, key, contentType,
                content.length, purpose, actorId, digest);
        return files.saveAndFlush(asset);
    }

    public byte[] read(UUID fileAssetId) {
        FileAsset asset = files.findAccessibleById(fileAssetId)
                .orElseThrow(() -> new IllegalStateException("invoice artifact is missing"));
        PrivateObjectContentReader reader = readers.getIfAvailable();
        if (reader != null) {
            return reader.readPrivate(asset.getStorageKey(), MAX_BYTES);
        }
        throw new IllegalStateException("private object storage is not configured");
    }

    public Optional<FileAsset> find(UUID fileAssetId) {
        return fileAssetId == null ? Optional.empty() : files.findAccessibleById(fileAssetId);
    }
}
