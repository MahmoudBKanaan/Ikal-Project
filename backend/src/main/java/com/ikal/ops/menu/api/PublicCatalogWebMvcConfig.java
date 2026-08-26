package com.ikal.ops.menu.api;

import java.time.Duration;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.CacheControl;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** Cache policy for public catalog assets packaged with the application. */
@Configuration(proxyBeanMethods = false)
public class PublicCatalogWebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/catalog/v1/**")
                .addResourceLocations("classpath:/static/catalog/")
                // Catalog filenames are stable, so revalidate periodically instead of pinning
                // changed artwork in the browser for a year.
                .setCacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic().mustRevalidate());
        registry.addResourceHandler("/catalog/**")
                .addResourceLocations("classpath:/static/catalog/")
                .setCacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePublic());
    }
}
