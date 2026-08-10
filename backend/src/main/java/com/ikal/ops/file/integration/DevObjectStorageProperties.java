package com.ikal.ops.file.integration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

/** Non-production S3-compatible object-storage connection used only by local/dev profiles. */
@ConfigurationProperties(prefix = "ikal.object-storage")
public record DevObjectStorageProperties(
        boolean enabled,
        String endpoint,
        String internalEndpoint,
        String region,
        String bucket,
        String accessKey,
        String secretKey) {

    public DevObjectStorageProperties {
        endpoint = required(endpoint, "endpoint");
        internalEndpoint = StringUtils.hasText(internalEndpoint)
                ? internalEndpoint.trim()
                : endpoint;
        region = required(region, "region");
        bucket = required(bucket, "bucket");
        accessKey = required(accessKey, "accessKey");
        secretKey = required(secretKey, "secretKey");
    }

    private static String required(String value, String field) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("ikal.object-storage." + field + " is required");
        }
        return value.trim();
    }
}
