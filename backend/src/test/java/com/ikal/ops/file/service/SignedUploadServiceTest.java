package com.ikal.ops.file.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.file.dto.SignedUploadUrl;
import com.ikal.ops.file.integration.PrivateUploadUrlSigner;
import com.ikal.ops.file.integration.SignedUploadProperties;
import com.ikal.ops.file.validation.FileSizeValidator;
import java.net.URI;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.util.unit.DataSize;

class SignedUploadServiceTest {
    private static final Instant NOW = Instant.parse("2026-07-13T10:00:00Z");

    @Test
    void directUploadIsDisabledByDefault() {
        SignedUploadService service = service(new SignedUploadProperties(false, null),
                new CapturingSigner());

        assertThatThrownBy(() -> service.create("image/png", 1024))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("direct upload is disabled");
    }

    @Test
    void generatesPrivateSignedPutWithOpaqueKeyBoundHeadersAndShortExpiry() {
        CapturingSigner signer = new CapturingSigner();
        SignedUploadService service = service(
                new SignedUploadProperties(true, Duration.ofMinutes(5)), signer);

        SignedUploadUrl result = service.create(" IMAGE/PNG ", 1024);

        assertThat(signer.storageKey).matches("files/[0-9a-f-]{36}");
        assertThat(signer.contentType).isEqualTo("image/png");
        assertThat(signer.sizeBytes).isEqualTo(1024);
        assertThat(signer.expiresAt).isEqualTo(NOW.plus(Duration.ofMinutes(5)));
        assertThat(result.uploadUrl()).isEqualTo(URI.create("https://storage.example/signed-put"));
        assertThat(result.expiresAt()).isEqualTo(signer.expiresAt);
        assertThat(result.requiredHeaders())
                .containsEntry("Content-Type", "image/png")
                .containsEntry("Content-Length", "1024");
    }

    @Test
    void rejectsSigningTtlLongerThanFifteenMinutes() {
        assertThatThrownBy(() -> new SignedUploadProperties(true, Duration.ofMinutes(16)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("signedUploadTtl must be between PT0S and PT15M");
    }

    private SignedUploadService service(
            SignedUploadProperties properties,
            PrivateUploadUrlSigner signer) {
        return new SignedUploadService(
                signer,
                properties,
                new FileSizeValidator(DataSize.ofMegabytes(10)),
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static final class CapturingSigner implements PrivateUploadUrlSigner {
        private String storageKey;
        private String contentType;
        private long sizeBytes;
        private Instant expiresAt;

        @Override
        public URI signPrivatePut(
                String storageKey,
                String contentType,
                long sizeBytes,
                Instant expiresAt) {
            this.storageKey = storageKey;
            this.contentType = contentType;
            this.sizeBytes = sizeBytes;
            this.expiresAt = expiresAt;
            return URI.create("https://storage.example/signed-put");
        }
    }
}
