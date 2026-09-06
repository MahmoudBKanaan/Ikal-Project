package com.ikal.ops.demo;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.errors.ErrorResponseException;
import java.io.ByteArrayInputStream;
import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Standalone demonstration runtime: local credentials and real private storage. */
@Configuration(proxyBeanMethods = false)
@Profile("demo")
public class DemoConfiguration {
    @Bean
    com.ikal.ops.notification.integration.PushNotificationGateway demoDisabledPushGateway() {
        return request -> { throw new IllegalStateException("External push delivery is disabled in demo"); };
    }

    @Bean
    JwtDecoder demoJwtDecoder(Environment environment) {
        for (String profile : environment.getActiveProfiles()) {
            if (!"demo".equals(profile)) {
                throw new IllegalStateException("The demo profile must run alone");
            }
        }
        // Browser sessions and the existing signed Local mobile scheme authenticate
        // against database identities. No OIDC discovery, keys, or bearer fallback.
        return token -> { throw new BadJwtException("Bearer authentication is disabled in demo"); };
    }

    @Bean
    ApplicationRunner demoPrivateBucket(
            @Qualifier("devMinioInternalClient") MinioClient storage,
            @Value("${ikal.object-storage.bucket}") String bucket) {
        return arguments -> {
            if (!storage.bucketExists(BucketExistsArgs.builder().bucket(bucket).build())) {
                storage.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
            }
            String key = "files/11111111-1111-4111-8111-111111111111";
            try {
                storage.statObject(StatObjectArgs.builder().bucket(bucket).object(key).build());
            } catch (ErrorResponseException exception) {
                if (!"NoSuchKey".equals(exception.errorResponse().code())) throw exception;
                byte[] content = new ClassPathResource("demo/sample-contract.txt").getContentAsByteArray();
                storage.putObject(PutObjectArgs.builder().bucket(bucket).object(key)
                        .stream(new ByteArrayInputStream(content), content.length, -1)
                        .contentType("text/plain").build());
            }
        };
    }
}
