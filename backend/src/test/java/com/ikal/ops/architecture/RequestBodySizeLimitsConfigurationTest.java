package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Properties;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;

@Tag("unit")
class RequestBodySizeLimitsConfigurationTest {

    @Test
    void configuresAlignedGlobalAndMultipartRequestLimits() {
        YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
        factory.setResources(new ClassPathResource("application.yml"));
        Properties properties = factory.getObject();

        assertThat(properties)
                .isNotNull()
                .containsEntry("ikal.http.max-request-body-size", "${MAX_REQUEST_BODY_SIZE:10MB}")
                .containsEntry("spring.servlet.multipart.max-request-size", "${MAX_REQUEST_BODY_SIZE:10MB}")
                .containsEntry("spring.servlet.multipart.max-file-size", "${MAX_UPLOAD_FILE_SIZE:10MB}");
    }
}
