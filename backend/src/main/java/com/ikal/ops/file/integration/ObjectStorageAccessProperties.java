package com.ikal.ops.file.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Fail-safe object-storage visibility configuration. */
@ConfigurationProperties(prefix = "ikal.object-storage")
public record ObjectStorageAccessProperties(ObjectStorageAccess access) {

    public ObjectStorageAccessProperties {
        access = access == null ? ObjectStorageAccess.PRIVATE : access;
        if (access != ObjectStorageAccess.PRIVATE) {
            throw new IllegalArgumentException("object storage access must be PRIVATE");
        }
    }
}
