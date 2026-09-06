package com.ikal.ops.file.integration;

import io.minio.BucketExistsArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.GetObjectArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import io.minio.http.Method;
import java.net.URI;
import java.io.InputStream;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Explicit MinIO/S3-compatible adapter for fake local CV direct-upload testing. */
@Configuration(proxyBeanMethods = false)
@Profile({"local", "dev", "demo"})
@ConditionalOnProperty(prefix = "ikal.object-storage", name = "enabled", havingValue = "true")
@EnableConfigurationProperties(DevObjectStorageProperties.class)
public class DevMinioObjectStorageConfig {

    @Bean
    MinioClient devMinioPublicClient(DevObjectStorageProperties properties) {
        return MinioClient.builder()
                .endpoint(properties.endpoint())
                .credentials(properties.accessKey(), properties.secretKey())
                .region(properties.region())
                .build();
    }

    @Bean
    MinioClient devMinioInternalClient(DevObjectStorageProperties properties) {
        return MinioClient.builder()
                .endpoint(properties.internalEndpoint())
                .credentials(properties.accessKey(), properties.secretKey())
                .region(properties.region())
                .build();
    }

    @Bean
    DevMinioObjectStorageAdapter devMinioObjectStorageAdapter(
            @Qualifier("devMinioPublicClient") MinioClient publicClient,
            @Qualifier("devMinioInternalClient") MinioClient internalClient,
            DevObjectStorageProperties properties) {
        return new DevMinioObjectStorageAdapter(
                publicClient, internalClient, properties.bucket(), Clock.systemUTC());
    }

    @Bean("devObjectStorage")
    HealthIndicator devObjectStorageHealthIndicator(
            @Qualifier("devMinioInternalClient") MinioClient internalClient,
            DevObjectStorageProperties properties) {
        return () -> {
            try {
                boolean bucketExists = internalClient.bucketExists(BucketExistsArgs.builder()
                        .bucket(properties.bucket())
                        .build());
                if (!bucketExists) {
                    return Health.down()
                            .withDetail("service", "development-object-storage")
                            .withDetail("reason", "private bucket is missing")
                            .build();
                }
                return Health.up()
                        .withDetail("service", "development-object-storage")
                        .withDetail("bucketExists", true)
                        .build();
            } catch (Exception exception) {
                return Health.down(exception)
                        .withDetail("service", "development-object-storage")
                        .build();
            }
        };
    }

    static final class DevMinioObjectStorageAdapter
            implements PrivateUploadUrlSigner, PrivateDownloadUrlSigner,
            PrivateObjectMetadataReader, PrivateObjectContentReader, PrivateObjectStorage {
        private final MinioClient publicClient;
        private final MinioClient internalClient;
        private final String bucket;
        private final Clock clock;

        DevMinioObjectStorageAdapter(
                MinioClient publicClient, MinioClient internalClient, String bucket, Clock clock) {
            this.publicClient = Objects.requireNonNull(publicClient, "publicClient is required");
            this.internalClient = Objects.requireNonNull(internalClient, "internalClient is required");
            this.bucket = Objects.requireNonNull(bucket, "bucket is required");
            this.clock = Objects.requireNonNull(clock, "clock is required");
        }

        @Override
        public URI signPrivatePut(
                String storageKey, String contentType, long sizeBytes, Instant expiresAt) {
            return presign(Method.PUT, storageKey, expiresAt);
        }

        @Override
        public URI signPrivateGet(String storageKey, Instant expiresAt) {
            return presign(Method.GET, storageKey, expiresAt);
        }

        @Override
        public PrivateObjectMetadata headPrivate(String storageKey) {
            try {
                StatObjectResponse response = internalClient.statObject(StatObjectArgs.builder()
                        .bucket(bucket)
                        .object(requiredStorageKey(storageKey))
                        .build());
                return new PrivateObjectMetadata(response.contentType(), response.size());
            } catch (Exception exception) {
                throw new IllegalStateException("development object metadata lookup failed", exception);
            }
        }

        @Override
        public void storePrivate(String storageKey, String contentType, long sizeBytes, InputStream content) {
            try {
                internalClient.putObject(PutObjectArgs.builder()
                        .bucket(bucket)
                        .object(requiredStorageKey(storageKey))
                        .stream(content, sizeBytes, -1)
                        .contentType(contentType)
                        .build());
            } catch (Exception exception) {
                throw new IllegalStateException("development object store failed", exception);
            }
        }

        @Override
        public void deletePrivate(String storageKey) {
            try {
                internalClient.removeObject(RemoveObjectArgs.builder()
                        .bucket(bucket)
                        .object(requiredStorageKey(storageKey))
                        .build());
            } catch (Exception exception) {
                throw new IllegalStateException("development object delete failed", exception);
            }
        }

        @Override
        public byte[] readPrivate(String storageKey, long maximumBytes) {
            if (maximumBytes <= 0) {
                throw new IllegalArgumentException("maximumBytes must be positive");
            }
            try (InputStream input = internalClient.getObject(GetObjectArgs.builder()
                    .bucket(bucket)
                    .object(requiredStorageKey(storageKey))
                    .build())) {
                byte[] content = input.readNBytes(Math.toIntExact(maximumBytes + 1));
                if (content.length > maximumBytes) {
                    throw new IllegalArgumentException("private object exceeds the permitted size");
                }
                return content;
            } catch (IllegalArgumentException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IllegalStateException("development object content read failed", exception);
            }
        }

        private URI presign(Method method, String storageKey, Instant expiresAt) {
            try {
                long seconds = Duration.between(clock.instant(), expiresAt).toSeconds();
                if (seconds < 1 || seconds > 900) {
                    throw new IllegalArgumentException("development signed URL expiry must be 1-900 seconds");
                }
                String url = publicClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
                        .method(method)
                        .bucket(bucket)
                        .object(requiredStorageKey(storageKey))
                        .expiry((int) seconds)
                        .build());
                return URI.create(url);
            } catch (IllegalArgumentException exception) {
                throw exception;
            } catch (Exception exception) {
                throw new IllegalStateException("development object URL signing failed", exception);
            }
        }

        private static String requiredStorageKey(String value) {
            if (value == null || value.isBlank() || value.length() > 1024
                    || value.startsWith("/") || value.contains("..")) {
                throw new IllegalArgumentException("storageKey is invalid");
            }
            return value;
        }
    }
}
