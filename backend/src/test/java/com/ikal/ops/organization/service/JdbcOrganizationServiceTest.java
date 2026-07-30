package com.ikal.ops.organization.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.stereotype.Service;

class JdbcOrganizationServiceTest {

    @Test
    void isTheProductionOrganizationServiceImplementation() {
        assertThat(OrganizationService.class).isAssignableFrom(JdbcOrganizationService.class);
        assertThat(JdbcOrganizationService.class.isAnnotationPresent(Service.class)).isTrue();
    }
}
