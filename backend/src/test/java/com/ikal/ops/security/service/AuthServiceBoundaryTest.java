package com.ikal.ops.security.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.repository.AppUserRepository;
import com.ikal.ops.security.repository.PasswordCredentialRepository;
import com.ikal.ops.security.repository.UserIdentityRepository;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

class AuthServiceBoundaryTest {

    @Test
    void authFacadeIsAServiceComposedOnlyFromSpecializedAuthServices() {
        assertThat(AuthService.class.getAnnotation(Service.class)).isNotNull();
        Set<Class<?>> dependencies = Arrays.stream(AuthService.class.getDeclaredFields())
                .map(field -> field.getType())
                .collect(Collectors.toSet());
        Set<Class<?>> expectedDependencies = Set.of(
                EmailPasswordLoginService.class,
                CustomerLoginService.class,
                EmailPasswordRegistrationService.class);

        assertThat(dependencies).isEqualTo(expectedDependencies);
    }

    @Test
    void authFacadeCannotBypassIdentityCredentialOrAccountSecurityBoundaries() {
        Set<Class<?>> directDependencies = Arrays.stream(AuthService.class.getDeclaredFields())
                .map(field -> field.getType())
                .collect(Collectors.toSet());

        Set<Class<?>> forbiddenDependencies = Set.of(
                AppUserRepository.class,
                UserIdentityRepository.class,
                PasswordCredentialRepository.class,
                PasswordHashService.class,
                LoginAttemptThrottle.class);

        assertThat(directDependencies).doesNotContainAnyElementsOf(forbiddenDependencies);
    }

    @Test
    void authFacadeExposesOnlyCoreSkbOperations() {
        assertThat(AuthService.class.getDeclaredMethods())
                .extracting(java.lang.reflect.Method::getName)
                .containsExactlyInAnyOrder("login", "customerLogin", "register");
    }
}
