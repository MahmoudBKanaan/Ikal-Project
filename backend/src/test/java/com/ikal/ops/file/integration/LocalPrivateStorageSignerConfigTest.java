package com.ikal.ops.file.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class LocalPrivateStorageSignerConfigTest {

    private final LocalPrivateStorageSignerConfig config = new LocalPrivateStorageSignerConfig();

    @Test
    void localUploadPlaceholderFailsClosed() {
        PrivateUploadUrlSigner signer = config.localPrivateUploadUrlSigner();

        assertThat(signer).isNotNull();
        assertThatThrownBy(() -> signer.signPrivatePut(
                        "opaque-key", "application/pdf", 42L, Instant.now().plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("private object storage upload signer is not configured");
    }

    @Test
    void localDownloadPlaceholderFailsClosed() {
        PrivateDownloadUrlSigner signer = config.localPrivateDownloadUrlSigner();

        assertThat(signer).isNotNull();
        assertThatThrownBy(() -> signer.signPrivateGet(
                        "opaque-key", Instant.now().plusSeconds(60)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("private object storage download signer is not configured");
    }

    @Test
    void localMetadataPlaceholderFailsClosed() {
        PrivateObjectMetadataReader reader = config.localPrivateObjectMetadataReader();

        assertThat(reader).isNotNull();
        assertThatThrownBy(() -> reader.headPrivate("opaque-key"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("private object storage metadata reader is not configured");
    }
}
