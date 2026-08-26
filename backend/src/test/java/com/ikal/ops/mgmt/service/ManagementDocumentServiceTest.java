package com.ikal.ops.mgmt.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.security.ResolvedScope;
import com.ikal.ops.security.ScopeType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

@ExtendWith(MockitoExtension.class)
class ManagementDocumentServiceTest {
    @Mock
    private JdbcTemplate jdbc;
    @Mock
    private PermissionService permissions;
    @Mock
    private AuditService audit;

    @Test
    void listsPromotionsAfterPermissionCheck() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(),
                companyId,
                "ceo",
                Set.of("promotion.manage"),
                Set.of(new ResolvedScope(ScopeType.IKAL_COMPANY, companyId)));
        when(permissions.hasPermission(eq(user), any(String.class), any(RequiredScope.class)))
                .thenAnswer(invocation -> "promotion.manage".equals(invocation.getArgument(1)));
        when(jdbc.query(any(String.class), any(RowMapper.class), eq(companyId), eq("PROMOTION")))
                .thenReturn(List.of());

        List<?> result = new ManagementDocumentService(jdbc, permissions, audit)
                .list("PROMOTION", null, user);

        assertThat(result).isEmpty();
        verify(permissions).require(eq(user), eq("promotion.manage"), any(RequiredScope.class));
    }

}
