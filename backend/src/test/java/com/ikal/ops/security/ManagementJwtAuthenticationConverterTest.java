package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.oauth2.jwt.Jwt;

@ExtendWith(MockitoExtension.class)
class ManagementJwtAuthenticationConverterTest {

    @Mock private CurrentUserResolver currentUserResolver;

    @Test
    void loadsBackendPermissionsAsMethodSecurityAuthorities() {
        UUID userId = UUID.randomUUID();
        UUID companyId = UUID.randomUUID();
        when(currentUserResolver.resolveSubject("keycloak-subject")).thenReturn(new CurrentUser(
                userId, companyId, "keycloak-subject",
                Set.of("security.user.manage", "security.role.read"), Set.of()));
        Jwt jwt = new Jwt(
                "token", Instant.now(), Instant.now().plusSeconds(60),
                Map.of("alg", "none"), Map.of("sub", "keycloak-subject"));

        var authentication = new ManagementJwtAuthenticationConverter(currentUserResolver).convert(jwt);

        assertThat(authentication.getAuthorities())
                .extracting("authority")
                .containsExactlyInAnyOrder("security.user.manage", "security.role.read");
        assertThat(authentication.getName()).isEqualTo("keycloak-subject");
    }
}
