package com.ikal.ops.common.api;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers pagination limit properties and the default {@link PageSizeEnforcer} bean (SKB §9.5).
 *
 * <p><strong>Add maximum page-size enforcement.</strong>
 */
@Configuration
@EnableConfigurationProperties(PaginationProperties.class)
public class PaginationConfiguration {

    /**
     * Application-wide page-size enforcer using {@link PaginationProperties#getMaxPageSize()}.
     */
    @Bean
    PageSizeEnforcer pageSizeEnforcer(PaginationProperties properties) {
        return properties.enforcer();
    }
}
