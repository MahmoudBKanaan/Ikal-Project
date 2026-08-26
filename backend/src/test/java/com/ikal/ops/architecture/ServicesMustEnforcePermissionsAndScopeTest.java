package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/**
 * Guards SKB rule: services must enforce permissions and scope.
 *
 * <p>SKB §9 / §13.2 / §16.8 require protected business services to authorize through
 * {@code PermissionService} and {@code RequiredScope}, not controllers alone.
 */
@Tag("unit")
class ServicesMustEnforcePermissionsAndScopeTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java");
    private static final Path PERMISSION_SERVICE =
            MAIN_JAVA.resolve("com/ikal/ops/security/PermissionService.java");
    private static final Path REQUIRED_SCOPE =
            MAIN_JAVA.resolve("com/ikal/ops/security/RequiredScope.java");

    private static final Path ALIGNMENT_DOC = Path.of("docs", "architecture", "SKB_V3_ALIGNMENT.md");
    private static final Path ACCESS_POLICY_DOC = Path.of("docs", "security", "ACCESS_POLICY.md");
    private static final Path SECURITY_MODEL_DOC = Path.of("docs", "security", "SECURITY_MODEL.md");
    private static final Path NON_NEGOTIABLE_DOC = Path.of("docs", "security", "NON_NEGOTIABLE_RULES.md");
    private static final Path MODULAR_MONOLITH_DOC = Path.of("docs", "architecture", "MODULAR_MONOLITH.md");

    private static final String MANDATORY_STATEMENT = "**Services must enforce permissions and scope.**";

    /**
     * Infrastructure services that participate in authz plumbing and are not required to inject
     * PermissionService into themselves.
     */
    private static final Set<String> EXEMPT_SERVICE_SIMPLE_NAMES = Set.of(
            "PermissionService",
            "UserPermissionQueryService",
            "AuditService",
            "AuditQueryService",
            "MessageService");

    @Test
    void should_documentServicesMustEnforcePermissionsAndScope() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8);
        String accessPolicy = Files.readString(ACCESS_POLICY_DOC, StandardCharsets.UTF_8);
        String securityModel = Files.readString(SECURITY_MODEL_DOC, StandardCharsets.UTF_8);
        String nonNegotiable = Files.readString(NON_NEGOTIABLE_DOC, StandardCharsets.UTF_8);
        String modularMonolith = Files.readString(MODULAR_MONOLITH_DOC, StandardCharsets.UTF_8);

        assertThat(alignment)
                .contains("## Services must enforce permissions and scope")
                .contains(MANDATORY_STATEMENT)
                .contains("PermissionService")
                .contains("RequiredScope");

        assertThat(accessPolicy)
                .contains(MANDATORY_STATEMENT)
                .contains("PermissionService")
                .contains("RequiredScope");

        assertThat(securityModel).contains(MANDATORY_STATEMENT);

        assertThat(nonNegotiable).contains(MANDATORY_STATEMENT);

        assertThat(modularMonolith).contains(MANDATORY_STATEMENT);
    }

    @Test
    void should_includeRuleInAlignedChecklistAndQuickRules() throws IOException {
        String alignment = Files.readString(ALIGNMENT_DOC, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);

        assertThat(alignment)
                .contains("requires that services must enforce permissions and scope")
                .contains("**services must enforce permissions and scope.**");
    }

    @Test
    void should_providePermissionServiceAndRequiredScopeApis() throws IOException {
        assertThat(PERMISSION_SERVICE).exists().isRegularFile();
        assertThat(REQUIRED_SCOPE).exists().isRegularFile();

        String permissionService = Files.readString(PERMISSION_SERVICE, StandardCharsets.UTF_8);
        String requiredScope = Files.readString(REQUIRED_SCOPE, StandardCharsets.UTF_8);

        assertThat(permissionService)
                .contains("class PermissionService")
                .contains("require(CurrentUser user, String permissionCode, RequiredScope scope)")
                .contains("hasPermission(CurrentUser user, String permissionCode, RequiredScope scope)")
                .contains("requireAny(CurrentUser user, List<String> permissionCodes, RequiredScope scope)");

        assertThat(requiredScope)
                .contains("record RequiredScope")
                .contains("ikalCompany(")
                .contains("legalEntity(")
                .contains("brand(")
                .contains("outlet(")
                .contains("kitchen(")
                .contains("isSatisfiedBy(CurrentUser user)");
    }

    @Test
    void should_requirePermissionServiceOnConcreteServicesThatAcceptCurrentUser() throws IOException {
        List<Path> serviceSources = findServiceSources();
        assertThat(serviceSources).isNotEmpty();

        List<String> violations = new ArrayList<>();

        for (Path serviceFile : serviceSources) {
            String source = Files.readString(serviceFile, StandardCharsets.UTF_8);
            String simpleName = stripJavaExtension(serviceFile.getFileName().toString());

            if (EXEMPT_SERVICE_SIMPLE_NAMES.contains(simpleName)) {
                continue;
            }
            if (isInterfaceOrAbstract(source)) {
                continue;
            }
            if (!acceptsCurrentUser(source)) {
                continue;
            }

            String relative = MAIN_JAVA.relativize(serviceFile).toString().replace('\\', '/');

            if (!referencesAuthorizationBoundary(source)) {
                violations.add(relative + ": accepts CurrentUser but does not reference an authorization boundary");
                continue;
            }
            if (!usesOwnershipOrDelegatedAuthorization(source) && !source.contains("RequiredScope")) {
                violations.add(relative + ": accepts CurrentUser but does not reference RequiredScope");
            }
            if (!usesPermissionEnforcementCall(source) && !usesOwnershipOrDelegatedAuthorization(source)) {
                violations.add(
                        relative
                                + ": accepts CurrentUser but does not call permissionService.require / hasPermission / requireAny");
            }
        }

        assertThat(violations)
                .as(
                        "Services must enforce permissions and scope on protected CurrentUser operations. Violations: %s",
                        violations)
                .isEmpty();
    }

    @Test
    void should_requireKnownDomainServicesToEnforcePermissionsAndScope() throws IOException {
        List<String> knownImplementations = List.of(
                "com/ikal/ops/brand/service/DefaultBrandService.java",
                "com/ikal/ops/legalentity/service/DefaultLegalEntityService.java",
                "com/ikal/ops/outlet/service/DefaultOutletService.java",
                "com/ikal/ops/kitchen/service/DefaultKitchenService.java");

        for (String relative : knownImplementations) {
            Path path = MAIN_JAVA.resolve(relative.replace('/', java.io.File.separatorChar));
            assertThat(path).as("Expected service %s", relative).exists().isRegularFile();

            String source = Files.readString(path, StandardCharsets.UTF_8);
            assertThat(source)
                    .as("%s must inject PermissionService", relative)
                    .contains("PermissionService")
                    .contains("permissionService");
            assertThat(source)
                    .as("%s must use RequiredScope", relative)
                    .contains("RequiredScope");
            assertThat(source)
                    .as("%s must call require for protected operations", relative)
                    .contains("permissionService.require(");
        }
    }

    private static List<Path> findServiceSources() throws IOException {
        if (!Files.isDirectory(MAIN_JAVA)) {
            return List.of();
        }
        try (Stream<Path> walk = Files.walk(MAIN_JAVA)) {
            return walk.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith("Service.java"))
                    .sorted()
                    .toList();
        }
    }

    private static boolean isInterfaceOrAbstract(String source) {
        // Prefer type-declaration lines over method modifiers.
        for (String line : source.split("\\R")) {
            String trimmed = line.strip();
            if (trimmed.startsWith("public interface ")
                    || trimmed.startsWith("interface ")
                    || trimmed.startsWith("public abstract class ")
                    || trimmed.startsWith("abstract class ")) {
                return true;
            }
        }
        return false;
    }

    private static boolean acceptsCurrentUser(String source) {
        return source.contains("CurrentUser ")
                || source.contains("CurrentUser,")
                || source.contains("CurrentUser)")
                || source.contains("(CurrentUser");
    }

    private static boolean usesPermissionEnforcementCall(String source) {
        return source.contains("permissionService.require(")
                || source.contains("permissionService.hasPermission(")
                || source.contains("permissionService.requireAny(")
                || source.contains("permissions.require(")
                || source.contains("PermissionService.require(");
    }

    private static boolean referencesAuthorizationBoundary(String source) {
        return source.contains("PermissionService")
                || (source.contains("user.hasPermission(") && source.contains("user.hasScope("))
                || usesOwnershipOrDelegatedAuthorization(source);
    }

    /**
     * Self-service operations authorize by authenticated ownership, while policy collaborators and
     * facade delegates enforce the same PermissionService/RequiredScope boundary one layer down.
     */
    private static boolean usesOwnershipOrDelegatedAuthorization(String source) {
        return source.contains("PermissionPolicy")
                || source.contains("permissionPolicy.")
                || source.contains("piiPolicy.require")
                || source.contains("Access.require")
                || source.contains("findByAppUserIdAndDeletedAtIsNull")
                || source.contains("currentUser.userId()")
                || (source.contains("user.hasPermission(") && source.contains("user.hasScope("))
                || source.contains("user.userId()")
                || source.contains("actor.userId()")
                || source.contains("uploadRequestService.")
                || source.contains("uploadCompletionService.")
                || source.contains("downloadUrlService.")
                || source.contains("deletionService.")
                || (source.contains("ManagementOrderDetailService")
                    && source.contains("details.getOrder("))
                || source.contains("CurrentUserResolver");
    }

    private static String stripJavaExtension(String fileName) {
        if (fileName.endsWith(".java")) {
            return fileName.substring(0, fileName.length() - ".java".length());
        }
        return fileName;
    }
}
