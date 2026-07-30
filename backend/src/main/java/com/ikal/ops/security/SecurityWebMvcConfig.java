package com.ikal.ops.security;

import java.util.List;
import java.util.Objects;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration(proxyBeanMethods = false)
public class SecurityWebMvcConfig implements WebMvcConfigurer {
    private final CurrentUserMethodArgumentResolver currentUserArgumentResolver;

    public SecurityWebMvcConfig(CurrentUserMethodArgumentResolver currentUserArgumentResolver) {
        this.currentUserArgumentResolver = Objects.requireNonNull(currentUserArgumentResolver);
    }

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(currentUserArgumentResolver);
    }
}
