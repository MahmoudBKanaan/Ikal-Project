package com.ikal.ops.file.integration;

import java.io.InputStream;

/** Provider-neutral storage port that exposes no public-write or public-ACL operation. */
public interface PrivateObjectStorage {

    void storePrivate(String storageKey, String contentType, long sizeBytes, InputStream content);

    /**
     * Removes an unpublished private object. Missing keys are ignored so cleanup of
     * expired upload tickets remains idempotent.
     */
    default void deletePrivate(String storageKey) {
        throw new UnsupportedOperationException("private object delete is not configured");
    }
}
