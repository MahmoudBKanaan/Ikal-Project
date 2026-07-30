package com.ikal.ops.file.integration;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** Signed-download settings with a short default and strict maximum lifetime. */
@ConfigurationProperties(prefix = "ikal.object-storage")
public record SignedDownloadProperties(Duration signedDownloadTtl) {
    private static final Duration DEFAULT_TTL = Duration.ofMinutes(2);
    private static final Duration MAXIMUM_TTL = Duration.ofMinutes(5);

    public SignedDownloadProperties {
        signedDownloadTtl = signedDownloadTtl == null ? DEFAULT_TTL : signedDownloadTtl;
        if (signedDownloadTtl.isZero() || signedDownloadTtl.isNegative()
                || signedDownloadTtl.compareTo(MAXIMUM_TTL) > 0) {
            throw new IllegalArgumentException("signedDownloadTtl must be between PT0S and PT5M");
        }
    }
}
