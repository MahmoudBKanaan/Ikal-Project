package com.ikal.ops.file.dto;

import java.net.URI;
import java.time.Instant;

/** Short-lived private download target that does not expose the internal storage key separately. */
public record SignedDownloadUrl(URI downloadUrl, Instant expiresAt) {
}
