package com.ikal.ops.file.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import io.minio.MinioClient;
import java.net.URI;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DevMinioObjectStorageConfigTest {

    private static final Instant NOW = Instant.parse("2026-08-01T12:00:00Z");

    @Test
    void signsPrivatePutAndGetUrlsWithoutMakingBucketPublic() {
        MinioClient client = MinioClient.builder()
                .endpoint("http://localhost:10000")
                .credentials("ikal_dev_minio", "ikal_dev_minio_password")
                .region("local")
                .build();
        DevMinioObjectStorageConfig.DevMinioObjectStorageAdapter adapter =
                new DevMinioObjectStorageConfig.DevMinioObjectStorageAdapter(
                        client, client, "ikal-dev", Clock.fixed(NOW, ZoneOffset.UTC));

        URI put = adapter.signPrivatePut(
                "cv/fake-applicant.pdf", "application/pdf", 128, NOW.plusSeconds(300));
        URI get = adapter.signPrivateGet("cv/fake-applicant.pdf", NOW.plusSeconds(120));

        assertThat(put.getScheme()).isEqualTo("http");
        assertThat(put.getHost()).isEqualTo("localhost");
        assertThat(put.getPort()).isEqualTo(10000);
        assertThat(put.getPath()).isEqualTo("/ikal-dev/cv/fake-applicant.pdf");
        assertThat(put.getQuery()).contains("X-Amz-Expires=300", "X-Amz-Signature=");
        assertThat(get.getQuery()).contains("X-Amz-Expires=120", "X-Amz-Signature=");
    }

    @Test
    void rejectsTraversalAndOutOfRangeExpiry() {
        MinioClient client = MinioClient.builder()
                .endpoint("http://localhost:10000")
                .credentials("ikal_dev_minio", "ikal_dev_minio_password")
                .build();
        DevMinioObjectStorageConfig.DevMinioObjectStorageAdapter adapter =
                new DevMinioObjectStorageConfig.DevMinioObjectStorageAdapter(
                        client, client, "ikal-dev", Clock.fixed(NOW, ZoneOffset.UTC));

        assertThatThrownBy(() -> adapter.signPrivateGet("../secret", NOW.plusSeconds(60)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> adapter.signPrivateGet("cv/file.pdf", NOW.plusSeconds(901)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void reportsUpOnlyWhenPrivateDevelopmentBucketExists() throws Exception {
        MinioClient internalClient = mock(MinioClient.class);
        when(internalClient.bucketExists(any())).thenReturn(true);
        DevObjectStorageProperties properties = new DevObjectStorageProperties(
                true, "http://localhost:10000", "http://object-storage:9000", "local",
                "ikal-dev", "ikal_dev_minio", "ikal_dev_minio_password");

        assertThat(new DevMinioObjectStorageConfig()
                .devObjectStorageHealthIndicator(internalClient, properties)
                .health().getStatus().getCode()).isEqualTo("UP");
    }
}
