package com.ikal.ops.file.integration;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Optional direct-upload settings; disabled by default with a tightly bounded URL lifetime. */
@ConfigurationProperties(prefix = "ikal.object-storage")
public record SignedUploadProperties(boolean directUploadEnabled, Duration signedUploadTtl) {
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);
    private static final Duration MAXIMUM_TTL = Duration.ofMinutes(15);

    public SignedUploadProperties {
        signedUploadTtl = signedUploadTtl == null ? DEFAULT_TTL : signedUploadTtl;
        if (signedUploadTtl.isZero() || signedUploadTtl.isNegative()
                || signedUploadTtl.compareTo(MAXIMUM_TTL) > 0) {
            throw new IllegalArgumentException("signedUploadTtl must be between PT0S and PT15M");
        }
    }
}
