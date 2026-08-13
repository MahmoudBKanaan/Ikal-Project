package com.ikal.ops.dashboard.service;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
class DashboardServiceTest { @Test void isScopeAwareService() { assertThat(DashboardService.class.getDeclaredMethods()).extracting("name").contains("load"); } }
