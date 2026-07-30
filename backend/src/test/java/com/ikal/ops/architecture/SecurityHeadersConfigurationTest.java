package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class SecurityHeadersConfigurationTest {

    private static final Path SECURITY_CONFIG = Path.of(
            "src", "main", "java", "com", "ikal", "ops", "security", "SecurityConfig.java");

    @Test
    void guardsRequiredHeaderPoliciesAgainstAccidentalRemoval() throws IOException {
        String source = Files.readString(SECURITY_CONFIG, StandardCharsets.UTF_8);

        assertThat(source)
                .contains("contentTypeOptions")
                .contains("frame.deny()")
                .contains("ReferrerPolicy.NO_REFERRER")
                .contains("contentSecurityPolicy")
                .contains("httpStrictTransportSecurity")
                .contains("includeSubDomains(true)")
                .contains("preload(true)")
                .contains("maxAgeInSeconds(31_536_000)")
                .contains("Permissions-Policy")
                .contains("Cross-Origin-Resource-Policy")
                .contains("Cross-Origin-Opener-Policy");
    }
}
