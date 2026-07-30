package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

@Tag("unit")
class RateLimitConfigurationTest {
    @Test
    void definesIndependentPoliciesForAllSkbAbuseBoundaries() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application.yml"));
        Properties properties = yaml.getObject();

        assertThat(properties).isNotNull();
        for (String policy : new String[] {
                "otp.request", "otp.verify",
                "public-form.contact", "public-form.job-application",
                "public-form.complaint", "public-form.rating",
                "login.internal", "login.customer", "login.google", "login.apple",
                "file-upload.applicant-cv", "file-upload.customer-attachment",
                "file-upload.content-image", "file-upload.sensitive-document"
        }) {
            assertThat(properties)
                    .as("rate-limit policy %s", policy)
                    .containsKey("ikal.rate-limit." + policy + ".maximum-requests")
                    .containsKey("ikal.rate-limit." + policy + ".window");
        }
        assertThat(properties)
                .containsKey("ikal.rate-limit.default.maximum-requests")
                .containsKey("ikal.rate-limit.default.window")
                .containsKey("ikal.rate-limit.default.fail-closed");
    }
}
