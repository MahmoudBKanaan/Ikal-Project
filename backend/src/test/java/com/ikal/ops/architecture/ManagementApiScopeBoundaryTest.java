package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ManagementApiScopeBoundaryTest {

    @Test
    void everyManagementControllerPropagatesCurrentUserForScopeResolution() throws Exception {
        Path sourceRoot = Path.of("src", "main", "java", "com", "ikal", "ops");
        int controllers = 0;
        try (Stream<Path> paths = Files.walk(sourceRoot)) {
            for (Path controller : paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString()
                            .endsWith("ManagementController.java"))
                    .toList()) {
                controllers++;
                assertThat(Files.readString(controller))
                        .as(controller.toString())
                        .contains("CurrentUser");
            }
        }
        assertThat(controllers).as("management controllers discovered").isPositive();
    }

    @Test
    void representativeManagementServicesRequireResourceOrTenantScope() throws Exception {
        assertScoped("brand/service/DefaultBrandService.java");
        assertScoped("menu/service/DefaultMenuManagementService.java");
        assertScoped("menu/service/DefaultMenuItemManagementService.java");
        assertScoped("order/service/DefaultManagementOrderSearchService.java");
        assertScoped("order/service/DefaultManagementOrderDetailService.java");
        assertScoped("complaint/service/DefaultManagementComplaintDetailService.java");
        assertScoped("content/service/DefaultContentManagementService.java");
        assertScoped("content/service/ManagementContactMessageSearchService.java");
        assertScoped("recruitment/service/JobPostManagementService.java");
        assertScoped("hr/service/EmployeeSearchService.java");
        assertScoped("hr/service/EmployeeDetailService.java");
        assertScoped("hr/service/HRRequestListingService.java");
    }

    private static void assertScoped(String relativePath) throws Exception {
        String source = Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
        assertThat(source).as(relativePath)
                .contains("CurrentUser")
                .containsAnyOf("RequiredScope", "user.hasScope(")
                .containsAnyOf("permissionService.require", "permissions.require",
                        "permissionService.hasPermission", "permissions.hasPermission",
                        "user.hasPermission(", "PermissionPolicy", "Access.require");
    }
}
