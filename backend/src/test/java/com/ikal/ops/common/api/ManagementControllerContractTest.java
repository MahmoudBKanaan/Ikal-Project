package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Complete compiled-controller contract gate for the protected management API surface. */
@Tag("architecture")
class ManagementControllerContractTest {
    private final ManagementOperationContractCustomizer customizer =
            new ManagementOperationContractCustomizer();

    @Test
    void everyManagementOperationHasExactMappingEnvelopePermissionScopeAndStableErrors()
            throws Exception {
        Set<String> permissionCatalogue = permissionCatalogue();
        Set<String> mappings = new HashSet<>();
        int operations = 0;

        for (Class<?> controller : controllerClasses()) {
            RequestMapping classMapping = AnnotatedElementUtils.findMergedAnnotation(
                    controller, RequestMapping.class);
            for (Method method : controller.getDeclaredMethods()) {
                RequestMapping route = AnnotatedElementUtils.findMergedAnnotation(
                        method, RequestMapping.class);
                if (route == null) continue;
                PreAuthorize authorization = authorization(controller, method);
                if (authorization == null) continue;
                List<String> permissions = ManagementOperationContractCustomizer.permissions(
                        authorization.value());
                if (permissions.isEmpty()) continue; // authenticated self-service, not management
                operations++;

                assertThat(route.method()).as(controller.getName() + "#" + method.getName())
                        .hasSize(1);
                String prefix = firstPath(classMapping);
                String suffix = firstPath(route);
                String key = route.method()[0] + " " + join(prefix, suffix);
                assertThat(mappings.add(key)).as("unique exact runtime mapping " + key).isTrue();

                assertThat(isEnvelope(method) || isBinaryDownload(method))
                        .as(key + " uses ApiResponse (binary downloads are the sole exception)")
                        .isTrue();
                assertThat(permissions).as(key + " permissions")
                        .allMatch(permissionCatalogue::contains);

                Operation documented = customizer.customize(
                        new Operation().responses(new ApiResponses()), method, controller);
                assertThat(documented.getExtensions().get(
                        ManagementOperationContractCustomizer.PERMISSIONS_EXTENSION))
                        .as(key + " generated permission contract").isEqualTo(permissions);
                assertThat(documented.getExtensions().get(
                        ManagementOperationContractCustomizer.SCOPE_EXTENSION))
                        .as(key + " generated scope contract")
                        .isEqualTo(acceptsCurrentUser(method) ? "EXACT" : "AUTHENTICATED");
                assertThat(documented.getResponses())
                        .as(key + " generated stable failure contract")
                        .containsKeys("400", "401", "403", "404", "409", "422", "429", "500");
            }
        }
        assertThat(operations).as("compiled management operations covered").isGreaterThan(400);
    }

    private static Set<String> permissionCatalogue() throws Exception {
        JsonNode root = new ObjectMapper().readTree(
                Path.of("..", "contracts", "permissions.json").toFile());
        Set<String> result = new HashSet<>();
        root.path("permissions").forEach(node -> result.add(node.path("code").asText()));
        return result;
    }

    private static List<Class<?>> controllerClasses() throws Exception {
        Path classes = Path.of("target", "classes");
        try (var files = Files.walk(classes)) {
            return files.filter(path -> path.getFileName().toString().endsWith("Controller.class"))
                    .map(classes::relativize)
                    .map(path -> path.toString().replace('\\', '.').replace('/', '.'))
                    .map(name -> name.substring(0, name.length() - ".class".length()))
                    .map(ManagementControllerContractTest::load)
                    .filter(type -> AnnotatedElementUtils.hasAnnotation(type, RestController.class))
                    .toList();
        }
    }

    private static Class<?> load(String name) {
        try {
            return Class.forName(name, false, ManagementControllerContractTest.class.getClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(exception);
        }
    }

    private static PreAuthorize authorization(Class<?> controller, Method method) {
        PreAuthorize annotation = AnnotatedElementUtils.findMergedAnnotation(method, PreAuthorize.class);
        return annotation != null ? annotation
                : AnnotatedElementUtils.findMergedAnnotation(controller, PreAuthorize.class);
    }

    private static String firstPath(RequestMapping mapping) {
        if (mapping == null || mapping.path().length == 0) return "";
        assertThat(mapping.path()).as("one canonical path per operation").hasSize(1);
        return mapping.path()[0];
    }

    private static String join(String prefix, String suffix) {
        String left = prefix == null ? "" : prefix.replaceAll("/$", "");
        if (suffix == null || suffix.isBlank() || suffix.equals("/")) return left;
        return left + (suffix.startsWith("/") ? suffix : "/" + suffix);
    }

    private static boolean isEnvelope(Method method) {
        return method.getReturnType() == com.ikal.ops.common.api.ApiResponse.class;
    }

    private static boolean isBinaryDownload(Method method) {
        if (method.getReturnType() != ResponseEntity.class
                || !(method.getGenericReturnType() instanceof ParameterizedType type)) return false;
        return type.getActualTypeArguments().length == 1
                && type.getActualTypeArguments()[0].getTypeName().equals("byte[]");
    }

    private static boolean acceptsCurrentUser(Method method) {
        return List.of(method.getParameterTypes()).contains(CurrentUser.class);
    }
}
