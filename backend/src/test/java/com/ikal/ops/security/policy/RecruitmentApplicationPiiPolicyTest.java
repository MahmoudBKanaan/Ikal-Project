package com.ikal.ops.security.policy;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
class RecruitmentApplicationPiiPolicyTest {
    @Mock private PermissionService permissions;

    @Test
    void requiresExplicitApplicantReadPermissionAtApplicationCompanyScope() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);

        new RecruitmentApplicationPiiPolicy(permissions).requireRead(user, companyId);

        verify(permissions).require(user, "recruitment.application.read",
                RequiredScope.ikalCompany(companyId));
    }

    @Test
    void doesNotTreatGeneralRecruitmentReadAsApplicantPiiRead() {
        UUID companyId = UUID.randomUUID();
        CurrentUser user = user(companyId);
        when(permissions.hasPermission(user, "recruitment.application.read",
                RequiredScope.ikalCompany(companyId))).thenReturn(false);

        assertThat(new RecruitmentApplicationPiiPolicy(permissions)
                .canRead(user, companyId)).isFalse();
        assertThat(RecruitmentApplicationPiiPolicy.READ)
                .isNotEqualTo("recruitment.read")
                .isEqualTo("recruitment.application.read");
    }

    @Test
    void evaluatesRequestedApplicationCompanyRatherThanCallerSuppliedBroadScope() {
        UUID userCompanyId = UUID.randomUUID();
        UUID otherCompanyId = UUID.randomUUID();
        CurrentUser user = user(userCompanyId);

        new RecruitmentApplicationPiiPolicy(permissions).requireRead(user, otherCompanyId);

        verify(permissions).require(user, "recruitment.application.read",
                RequiredScope.ikalCompany(otherCompanyId));
    }

    private static CurrentUser user(UUID companyId) {
        return new CurrentUser(UUID.randomUUID(), companyId, "recruiter",
                Set.of("recruitment.application.read"), Set.of());
    }
}
