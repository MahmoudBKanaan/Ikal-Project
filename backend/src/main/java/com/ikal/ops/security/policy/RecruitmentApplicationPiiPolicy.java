package com.ikal.ops.security.policy;

import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Central authorization boundary for applicant identity, contact details and CV references. */
@Component
public class RecruitmentApplicationPiiPolicy {
    public static final String READ = "recruitment.application.read";

    private final PermissionService permissions;

    public RecruitmentApplicationPiiPolicy(PermissionService permissions) {
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
    }

    public void requireRead(CurrentUser user, UUID applicationCompanyId) {
        Objects.requireNonNull(user, "user is required");
        permissions.require(user, READ, RequiredScope.ikalCompany(
                Objects.requireNonNull(applicationCompanyId, "applicationCompanyId is required")));
    }

    public boolean canRead(CurrentUser user, UUID applicationCompanyId) {
        Objects.requireNonNull(user, "user is required");
        return permissions.hasPermission(user, READ, RequiredScope.ikalCompany(
                Objects.requireNonNull(applicationCompanyId, "applicationCompanyId is required")));
    }
}
