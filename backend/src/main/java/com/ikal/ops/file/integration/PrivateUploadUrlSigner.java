package com.ikal.ops.file.integration;

import java.net.URI;
import java.time.Instant;

/** Provider adapter contract for a time-limited signed PUT into private object storage. */
public interface PrivateUploadUrlSigner {

    URI signPrivatePut(
            String storageKey,
            String contentType,
            long sizeBytes,
            Instant expiresAt);
}
