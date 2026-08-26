package com.ikal.ops.security.policy;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import org.springframework.stereotype.Component;

/** Permission and tenant-scope boundary for customer management operations. */
@Component
public class CustomerManagementPermissionPolicy {
    public static final String READ = "customer.read";
    public static final String MANAGE = "customer.manage";
    public static final String EXPORT = "customer.export";
    public static final String SENSITIVE_READ = "customer.sensitive.read";
    public static final String PRIVACY_MANAGE = "customer.privacy.manage";

    private final PermissionService permissionService;

    public CustomerManagementPermissionPolicy(PermissionService permissionService) {
        this.permissionService = Objects.requireNonNull(
                permissionService, "permissionService is required");
    }

    public void requireRead(CurrentUser user) {
        require(user, READ);
    }

    public void requireManage(CurrentUser user) {
        require(user, MANAGE);
    }

    public void requireExport(CurrentUser user) {
        require(user, EXPORT);
    }

    public void requirePrivacyManage(CurrentUser user) {
        require(user, PRIVACY_MANAGE);
    }

    public boolean canReadSensitive(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
        return permissionService.hasPermission(
                user, SENSITIVE_READ, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }

    private void require(CurrentUser user, String permission) {
        Objects.requireNonNull(user, "user is required");
        permissionService.require(
                user, permission, RequiredScope.ikalCompany(user.ikalCompanyId()));
    }
}
