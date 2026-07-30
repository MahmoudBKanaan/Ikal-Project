package com.ikal.ops.file.integration;

import java.io.InputStream;

/** Provider-neutral storage port that exposes no public-write or public-ACL operation. */
public interface PrivateObjectStorage {

    void storePrivate(String storageKey, String contentType, long sizeBytes, InputStream content);
}
