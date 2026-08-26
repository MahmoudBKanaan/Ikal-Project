package com.ikal.ops.management;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.OpenApiConfig;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag("integration")
class ManagementApiIntegrationTest {
    private static final Path SOURCE_ROOT = Path.of("src", "main", "java");
    private static final Path JAVA_ROOT = SOURCE_ROOT.resolve(Path.of("com", "ikal", "ops"));

    private static final Map<String, String> REPRESENTATIVE_CONTROLLERS = Map.ofEntries(
            Map.entry("/api/v1/legal-entities/**", "legalentity/api/LegalEntityController.java"),
            Map.entry("/api/v1/brands/**", "brand/api/BrandController.java"),
            Map.entry("/api/v1/outlets/**", "outlet/api/OutletController.java"),
            Map.entry("/api/v1/kitchens/**", "kitchen/api/KitchenController.java"),
            Map.entry("/api/v1/menus/**", "menu/api/MenuManagementController.java"),
            Map.entry("/api/v1/menu/**", "menu/api/MenuItemAdminController.java"),
            Map.entry("/api/v1/orders/**", "order/api/OrderManagementController.java"),
            Map.entry("/api/v1/payments/**", "payment/api/PaymentManagementController.java"),
            Map.entry("/api/v1/ratings/**", "rating/api/RatingManagementController.java"),
            Map.entry("/api/v1/delivery/**", "delivery/api/DeliveryManagementController.java"),
            Map.entry("/api/v1/deliveries/**", "delivery/api/DeliveryManagementController.java"),
            Map.entry("/api/v1/complaints/**", "complaint/api/ManagementComplaintController.java"),
            Map.entry("/api/v1/customers/**", "customer/api/CustomerManagementController.java"),
            Map.entry("/api/v1/content/**", "content/api/ContentManagementController.java"),
            Map.entry("/api/v1/recruitment/**", "recruitment/api/RecruitmentJobManagementController.java"),
            Map.entry("/api/v1/hr/**", "hr/api/EmployeeManagementController.java"),
            Map.entry("/api/v1/security/**", "security/api/SecurityController.java"),
            Map.entry("/api/v1/audit/**", "audit/api/AuditController.java"));

    @Test
    void everyManagementOpenApiFamilyIsBackedByARealController() throws Exception {
        assertThat(OpenApiConfig.MANAGEMENT_API_PATHS)
                .containsExactlyInAnyOrderElementsOf(REPRESENTATIVE_CONTROLLERS.keySet());

        REPRESENTATIVE_CONTROLLERS.forEach((pattern, relativeFile) -> {
            String source = read(relativeFile);
            String basePath = pattern.substring(0, pattern.length() - 3);
            assertThat(source).contains("@RestController");
            assertThat(source.contains("@RequestMapping(\"" + basePath)
                    || (source.contains("@RequestMapping(\"/api/v1\")")
                            && source.contains("\"" + basePath.substring("/api/v1".length()))))
                    .as("controller maps management family %s", basePath)
                    .isTrue();
        });
    }

    @Test
    void everyManagementHandlerHasAnExplicitPermissionBoundary() throws Exception {
        List<Class<?>> controllers = managementControllers();

        assertThat(controllers).isNotEmpty();
        assertThat(controllers).allSatisfy(controller -> {
            PreAuthorize classBoundary = controller.getAnnotation(PreAuthorize.class);
            Stream.of(controller.getDeclaredMethods())
                    .filter(ManagementApiIntegrationTest::isHandler)
                    .forEach(method -> assertThat(
                            classBoundary != null || method.getAnnotation(PreAuthorize.class) != null)
                            .as("%s#%s has an explicit permission boundary",
                                    controller.getSimpleName(), method.getName())
                            .isTrue());
        });
    }

    @Test
    void managementModulesShareEnvelopePaginationAndSafeListInfrastructure() throws Exception {
        String pagination = read("common/api/ManagementListPaginationAdvice.java");
        String security = read("security/SecurityConfig.java");
        String openApi = read("common/api/OpenApiConfig.java");

        assertThat(pagination).contains("ApiResponse", "PageResponse", "PaginationRequest.of",
                "SAFE_SORTS", "SAFE_FILTERS")
                .contains("/api/v1/public/", "/api/v1/customer/");
        assertThat(security).contains("/api/v1/**", ".authenticated()")
                .contains("/api/v1/public/**", ".permitAll()");
        assertThat(openApi).contains("MANAGEMENT_API_GROUP", "MANAGEMENT_API_PATHS",
                "Ikal IFM Management API v1", "BEARER_AUTH");
    }

    @Test
    void managementDocumentationCannotIncludeAnonymousOrSelfServiceFamilies() {
        assertThat(OpenApiConfig.MANAGEMENT_API_PATHS)
                .noneMatch(path -> path.startsWith("/api/v1/public/"))
                .noneMatch(path -> path.startsWith("/api/v1/customer/"))
                .noneMatch(path -> path.startsWith("/api/v1/auth/"))
                .noneMatch(path -> path.contains("webhook"));
    }

    private static List<Class<?>> managementControllers() throws Exception {
        try (Stream<Path> files = Files.walk(JAVA_ROOT)) {
            return files.filter(path -> path.getFileName().toString().endsWith("Controller.java"))
                    .filter(path -> {
                        String source = read(path);
                        return Stream.of(OpenApiConfig.MANAGEMENT_API_PATHS)
                                .map(pattern -> pattern.substring(0, pattern.length() - 3))
                                .anyMatch(base -> source.contains("@RequestMapping(\"" + base)
                                        || (source.contains("@RequestMapping(\"/api/v1\")")
                                                && source.contains("\"" + base.substring("/api/v1".length()))));
                    })
                    .map(ManagementApiIntegrationTest::classForSource)
                    .toList();
        }
    }

    private static boolean isHandler(java.lang.reflect.Method method) {
        return method.isAnnotationPresent(GetMapping.class)
                || method.isAnnotationPresent(PostMapping.class)
                || method.isAnnotationPresent(PatchMapping.class)
                || method.isAnnotationPresent(PutMapping.class)
                || method.isAnnotationPresent(DeleteMapping.class)
                || method.isAnnotationPresent(RequestMapping.class);
    }

    private static Class<?> classForSource(Path source) {
        Path relative = SOURCE_ROOT.relativize(source);
        String className = relative.toString()
                .replace('\\', '.')
                .replace('/', '.')
                .replaceFirst("\\.java$", "");
        try {
            return Class.forName(className);
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException("Unable to load management controller " + className, exception);
        }
    }

    private static String read(String relativePath) {
        return read(JAVA_ROOT.resolve(relativePath));
    }

    private static String read(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read " + path, exception);
        }
    }
}
