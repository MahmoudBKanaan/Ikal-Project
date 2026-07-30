package com.ikal.ops.common.ratelimit;

import java.util.Objects;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class PublicApiRateLimitWebMvcConfig implements WebMvcConfigurer {
    private final PublicApiRateLimitInterceptor interceptor;

    public PublicApiRateLimitWebMvcConfig(PublicApiRateLimitInterceptor interceptor) {
        this.interceptor = Objects.requireNonNull(interceptor, "interceptor is required");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(interceptor).addPathPatterns("/api/v1/public/**");
    }
}
