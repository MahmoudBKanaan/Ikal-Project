package com.ikal.ops.organization.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

class JdbcOrganizationServiceTest {

    @Test
    void isTheProductionOrganizationServiceImplementation() {
        assertThat(OrganizationService.class).isAssignableFrom(DefaultOrganizationService.class);
        assertThat(DefaultOrganizationService.class.isAnnotationPresent(Service.class)).isTrue();
    }
}
