package com.ikal.ops.file.integration;

import java.net.URI;
import java.time.Instant;

/** Provider adapter contract for a time-limited signed GET from private object storage. */
public interface PrivateDownloadUrlSigner {

    URI signPrivateGet(String storageKey, Instant expiresAt);
}
