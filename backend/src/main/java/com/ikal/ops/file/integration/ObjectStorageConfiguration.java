package com.ikal.ops.file.integration;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({
        ObjectStorageAccessProperties.class,
        SignedUploadProperties.class,
        SignedDownloadProperties.class
})
public class ObjectStorageConfiguration {
}
