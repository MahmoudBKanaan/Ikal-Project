package com.ikal.ops.security.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerManagementPermissionPolicyTest {
    @Mock private PermissionService permissionService;

    @Test
    void readPolicyRequiresCustomerReadWithinAuthenticatedCompany() {
        CurrentUser user = manager("customer.read");

        new CustomerManagementPermissionPolicy(permissionService).requireRead(user);

        verify(permissionService).require(
                user, "customer.read", RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void managePolicyRequiresCustomerManageWithinAuthenticatedCompany() {
        CurrentUser user = manager("customer.manage");

        new CustomerManagementPermissionPolicy(permissionService).requireManage(user);

        verify(permissionService).require(
                user, "customer.manage", RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void exposesOnlyDatabaseBackedCustomerPermissionCodes() {
        assertThat(CustomerManagementPermissionPolicy.READ).isEqualTo("customer.read");
        assertThat(CustomerManagementPermissionPolicy.MANAGE).isEqualTo("customer.manage");
        assertThat(CustomerManagementPermissionPolicy.EXPORT).isEqualTo("customer.export");
        assertThat(CustomerManagementPermissionPolicy.SENSITIVE_READ)
                .isEqualTo("customer.sensitive.read");
        assertThat(CustomerManagementPermissionPolicy.PRIVACY_MANAGE)
                .isEqualTo("customer.privacy.manage");
    }

    @Test
    void exportPolicyRequiresExplicitExportPermissionWithinAuthenticatedCompany() {
        CurrentUser user = manager("customer.export");

        new CustomerManagementPermissionPolicy(permissionService).requireExport(user);

        verify(permissionService).require(
                user, "customer.export", RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    @Test
    void sensitiveReadIsCheckedWithinAuthenticatedCompanyWithoutImplicitGrant() {
        CurrentUser user = manager("customer.read");

        assertThat(new CustomerManagementPermissionPolicy(permissionService)
                .canReadSensitive(user)).isFalse();

        verify(permissionService).hasPermission(
                user, "customer.sensitive.read",
                RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private static CurrentUser manager(String permission) {
        return new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer-manager",
                Set.of(permission), Set.of());
    }
}
