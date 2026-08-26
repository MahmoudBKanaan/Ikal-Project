package com.ikal.ops.organization.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class DepartmentTest {

    @Test
    void createsActiveDepartmentWithNormalizedCodeAndRequiredNames() {
        UUID companyId = UUID.randomUUID();
        Department department = new Department(
                companyId,
                UUID.randomUUID(),
                UUID.randomUUID(),
                "  OPS  ",
                " Operations ",
                "العمليات",
                null);

        assertThat(department.getIkalCompanyId()).isEqualTo(companyId);
        assertThat(department.getCode()).isEqualTo("ops");
        assertThat(department.getNameEn()).isEqualTo("Operations");
        assertThat(department.getStatus()).isEqualTo(OrganizationalStatus.ACTIVE);
    }

    @Test
    void activateAndDeactivateAreIdempotentLifecycleTransitions() {
        Department department = new Department(
                UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "hr", "HR", "الموارد", null);
        department.deactivate();
        department.deactivate();
        assertThat(department.getStatus()).isEqualTo(OrganizationalStatus.INACTIVE);
        department.activate();
        department.activate();
        assertThat(department.getStatus()).isEqualTo(OrganizationalStatus.ACTIVE);
    }

    @Test
    void rejectsBlankBilingualNames() {
        assertThatThrownBy(() -> new Department(
                        UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), "ops", " ", "العمليات", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("nameEn is required");
    }
}
