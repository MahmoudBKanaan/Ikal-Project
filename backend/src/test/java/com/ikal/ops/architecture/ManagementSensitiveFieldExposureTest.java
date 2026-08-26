package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

@Tag("architecture")
class ManagementSensitiveFieldExposureTest {
    private static final Pattern RESPONSE_RECORD = Pattern.compile(
            "record\\s+\\w*(?:Response|Summary|Detail)\\s*\\((.*?)\\)\\s*\\{?",
            Pattern.DOTALL);

    @Test
    void managementResponseDtosNeverContainCredentialOrPaymentSecretMaterial() throws Exception {
        Path root = Path.of("src", "main", "java", "com", "ikal", "ops");
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path dto : paths.filter(Files::isRegularFile)
                    .filter(path -> path.toString().contains("dto"))
                    .filter(path -> isManagementResponseName(path.getFileName().toString()))
                    .toList()) {
                String source = Files.readString(dto);
                assertThat(responseSurface(source)).as(dto.toString())
                        .doesNotContain("passwordhash", "password_hash", "cvv",
                                "cardnumber", "card_number",
                                "credentialreference", "credential_reference",
                                "secretvalue", "secret_value");
            }
        }
    }

    @Test
    void applicantPiiProjectionRequiresPermissionScopedPolicyAndAudit() throws Exception {
        assertThat(source("recruitment/api/RecruitmentApplicationDetailController.java"))
                .contains("hasAuthority('recruitment.application.read')");
        assertThat(source("recruitment/service/ManagementJobApplicationDetailService.java"))
                .contains("RecruitmentApplicationPiiPolicy", "piiPolicy.requireRead", "AuditService");
    }

    @Test
    void employeeAndContactPiiProjectionsRequirePermissionAndScope() throws Exception {
        assertThat(source("hr/api/EmployeeDetailController.java"))
                .contains("hasAuthority('hr.employee.sensitive.read')");
        assertThat(source("hr/service/EmployeeDetailService.java"))
                .contains("SENSITIVE_READ_PERMISSION", "RequiredScope")
                .containsAnyOf("permissions.require", "permissions.hasPermission");
        assertThat(source("content/api/ContactMessageManagementController.java"))
                .contains("hasAuthority('content.contact_message.read')");
        assertThat(source("content/service/ManagementContactMessageSearchService.java"))
                .contains("RequiredScope.ikalCompany", "permissions.require");
    }

    @Test
    void rawIntegrationPayloadRequiresDedicatedPermissionAndAudit() throws Exception {
        assertThat(source("platformorder/service/DefaultRestrictedRawPayloadReadService.java"))
                .contains("RAW_PAYLOAD_READ", "permissionService.require", "AuditService");
    }

    private static boolean isManagementResponseName(String name) {
        return name.contains("Management") || name.endsWith("Response.java")
                || name.endsWith("Summary.java") || name.endsWith("Detail.java");
    }

    private static String source(String relativePath) throws Exception {
        return Files.readString(Path.of("src", "main", "java", "com", "ikal", "ops")
                .resolve(relativePath));
    }

    private static String responseSurface(String source) {
        StringBuilder responses = new StringBuilder();
        var matcher = RESPONSE_RECORD.matcher(source);
        while (matcher.find()) responses.append(matcher.group()).append('\n');
        if (responses.isEmpty()) responses.append(source);
        return responses.toString().toLowerCase(Locale.ROOT);
    }
}
