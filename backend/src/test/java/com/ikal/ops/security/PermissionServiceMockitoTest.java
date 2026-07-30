package com.ikal.ops.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PermissionServiceMockitoTest {

    @Mock
    private PermissionService permissionService;

    @Test
    void mockitoSupportsIsolatedPermissionServiceTests() {
        UUID userId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                userId,
                UUID.randomUUID(),
                "oidc-subject",
                Set.of("orders.order.read"),
                Set.of(new ResolvedScope(ScopeType.OUTLET, outletId)));
        RequiredScope outletScope = RequiredScope.outlet(outletId);

        when(permissionService.hasPermission(user, "orders.order.read", outletScope)).thenReturn(true);

        assertThat(permissionService.hasPermission(user, "orders.order.read", outletScope)).isTrue();
        verify(permissionService).hasPermission(user, "orders.order.read", outletScope);
    }
}
