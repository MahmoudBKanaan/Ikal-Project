package com.ikal.ops.file.integration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Fail-closed signer placeholders for local environments where object storage is disabled. */
@Configuration(proxyBeanMethods = false)
@Profile({"local", "dev"})
@ConditionalOnProperty(
        prefix = "ikal.object-storage",
        name = "enabled",
        havingValue = "false",
        matchIfMissing = true)
public class LocalPrivateStorageSignerConfig {

    @Bean
    @ConditionalOnMissingBean(PrivateUploadUrlSigner.class)
    PrivateUploadUrlSigner localPrivateUploadUrlSigner() {
        return (storageKey, contentType, sizeBytes, expiresAt) -> {
            throw new IllegalStateException("private object storage upload signer is not configured");
        };
    }

    @Bean
    @ConditionalOnMissingBean(PrivateDownloadUrlSigner.class)
    PrivateDownloadUrlSigner localPrivateDownloadUrlSigner() {
        return (storageKey, expiresAt) -> {
            throw new IllegalStateException("private object storage download signer is not configured");
        };
    }

    @Bean
    @ConditionalOnMissingBean(PrivateObjectMetadataReader.class)
    PrivateObjectMetadataReader localPrivateObjectMetadataReader() {
        return storageKey -> {
            throw new IllegalStateException("private object storage metadata reader is not configured");
        };
    }
}
