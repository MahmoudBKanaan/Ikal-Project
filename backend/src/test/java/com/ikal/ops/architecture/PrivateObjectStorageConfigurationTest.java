package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class PrivateObjectStorageConfigurationTest {

    @Test
    void everyEnvironmentProfileConfiguresPrivateObjectStorage() throws Exception {
        for (String profile : new String[] {"local", "dev", "staging", "production"}) {
            String yaml = Files.readString(Path.of(
                    "src", "main", "resources", "application-" + profile + ".yml"),
                    StandardCharsets.UTF_8);

            assertThat(yaml)
                    .as("object storage access in %s", profile)
                    .contains(
                            "object-storage:",
                            "access: PRIVATE",
                            "direct-upload-enabled: ${OBJECT_STORAGE_DIRECT_UPLOAD_ENABLED:false}",
                            "signed-upload-ttl: ${OBJECT_STORAGE_SIGNED_UPLOAD_TTL:PT5M}",
                            "signed-download-ttl: ${OBJECT_STORAGE_SIGNED_DOWNLOAD_TTL:PT2M}")
                    .doesNotContain("PUBLIC_READ", "public-read", "publicRead");
        }
    }
}
