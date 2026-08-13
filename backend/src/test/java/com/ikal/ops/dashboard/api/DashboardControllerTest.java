package com.ikal.ops.dashboard.api;
import static org.assertj.core.api.Assertions.assertThat;
import org.junit.jupiter.api.Test;
class DashboardControllerTest { @Test void exposesManagementDashboardController() { assertThat(DashboardController.class).isNotNull(); } }
