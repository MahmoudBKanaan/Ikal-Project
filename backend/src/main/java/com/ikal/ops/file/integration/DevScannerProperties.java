package com.ikal.ops.file.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Fake/resettable scanner controls that are valid only for local and dev profiles. */
@ConfigurationProperties(prefix = "ikal.file.dev-scanner")
public record DevScannerProperties(boolean enabled, Outcome defaultOutcome) {

    public DevScannerProperties {
        defaultOutcome = defaultOutcome == null ? Outcome.AUTO : defaultOutcome;
    }

    public enum Outcome {
        AUTO,
        CLEAN,
        PENDING,
        REJECTED,
        FAILURE
    }
}
