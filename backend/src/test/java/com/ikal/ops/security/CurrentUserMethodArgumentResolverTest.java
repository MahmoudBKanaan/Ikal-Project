package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.MethodParameter;

@ExtendWith(MockitoExtension.class)
class CurrentUserMethodArgumentResolverTest {
    @Mock private CurrentUserResolver currentUserResolver;

    @Test
    void resolvesCurrentUserOnlyFromTrustedAuthenticationResolver() throws Exception {
        CurrentUser expected = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "subject", Set.of("security.user.read"), Set.of());
        when(currentUserResolver.currentUser()).thenReturn(expected);
        CurrentUserMethodArgumentResolver resolver = new CurrentUserMethodArgumentResolver(currentUserResolver);
        Method method = Handler.class.getDeclaredMethod("securityAdmin", CurrentUser.class, String.class);

        assertThat(resolver.supportsParameter(new MethodParameter(method, 0))).isTrue();
        assertThat(resolver.supportsParameter(new MethodParameter(method, 1))).isFalse();
        assertThat(resolver.resolveArgument(new MethodParameter(method, 0), null, null, null))
                .isSameAs(expected);
        verify(currentUserResolver).currentUser();
    }

    private static final class Handler {
        @SuppressWarnings("unused")
        void securityAdmin(CurrentUser currentUser, String requestValue) {
        }
    }
}
