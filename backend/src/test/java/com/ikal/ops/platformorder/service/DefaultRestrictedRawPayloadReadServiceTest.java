package com.ikal.ops.platformorder.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.platformorder.repository.PlatformOrderPayloadRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

@ExtendWith(MockitoExtension.class)
class DefaultRestrictedRawPayloadReadServiceTest {
    @Mock PlatformOrderPayloadRepository repository;
    @Mock PermissionService permissionService;
    @Mock AuditService auditService;

    @Test
    void checksDedicatedPermissionBeforeReadingAndAuditsSuccessfulAccess() {
        UUID id = UUID.randomUUID();
        CurrentUser user = user();
        when(repository.findRestrictedRawPayloadByIdAndCompanyId(id,user.ikalCompanyId()))
                .thenReturn(Optional.of("{\"id\":١٢٣}"));

        String result = service().read(id, user);

        assertThat(result).isEqualTo("{\"id\":١٢٣}");
        InOrder order = inOrder(permissionService, repository, auditService);
        order.verify(permissionService).require(user,
                DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ,
                RequiredScope.ikalCompany(user.ikalCompanyId()));
        order.verify(repository).findRestrictedRawPayloadByIdAndCompanyId(id,user.ikalCompanyId());
        order.verify(auditService).recordSensitiveRead("platform_order_payload", id);
    }

    @Test
    void deniedPermissionNeverTouchesRestrictedStorageOrAuditSuccessPath() {
        UUID id = UUID.randomUUID();
        CurrentUser user = user();
        org.mockito.Mockito.doThrow(new AccessDeniedException("denied"))
                .when(permissionService).require(user,
                        DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ,
                        RequiredScope.ikalCompany(user.ikalCompanyId()));

        assertThatThrownBy(() -> service().read(id, user))
                .isInstanceOf(AccessDeniedException.class);
        verify(repository, never()).findRestrictedRawPayloadByIdAndCompanyId(id,user.ikalCompanyId());
        verify(auditService, never()).recordSensitiveRead("platform_order_payload", id);
    }

    private DefaultRestrictedRawPayloadReadService service() {
        return new DefaultRestrictedRawPayloadReadService(repository, permissionService, auditService);
    }

    private static CurrentUser user() {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "subject",
                Set.of(DefaultRestrictedRawPayloadReadService.RAW_PAYLOAD_READ), Set.of());
    }
}
