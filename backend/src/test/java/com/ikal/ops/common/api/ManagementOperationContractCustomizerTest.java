package com.ikal.ops.common.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.CurrentUser;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.responses.ApiResponses;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.method.HandlerMethod;

class ManagementOperationContractCustomizerTest {
    private final ManagementOperationContractCustomizer customizer =
            new ManagementOperationContractCustomizer();

    @Test
    void publishesPermissionsExactScopeFailureEnvelopeAndStableCodesFromRuntimeMethod() throws Exception {
        Operation operation = customize("managed");

        assertThat(operation.getExtensions().get(
                ManagementOperationContractCustomizer.PERMISSIONS_EXTENSION))
                .isEqualTo(List.of("menu.read", "menu.manage"));
        assertThat(operation.getExtensions().get(
                ManagementOperationContractCustomizer.SCOPE_EXTENSION)).isEqualTo("EXACT");
        assertThat(operation.getExtensions().get(
                ManagementOperationContractCustomizer.ERROR_CODES_EXTENSION))
                .asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.MAP)
                .containsEntry("403", List.of(ErrorCodes.SECURITY_ACCESS_DENIED))
                .containsEntry("409", List.of(ErrorCodes.RESOURCE_CONFLICT))
                .containsEntry("422", List.of(ErrorCodes.BUSINESS_RULE_VIOLATION));
        assertThat(operation.getResponses()).containsKeys(
                "400", "401", "403", "404", "409", "422", "429", "500");
        operation.getResponses().values().forEach(response -> assertThat(response.getContent()
                        .get(org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
                        .getSchema().get$ref())
                .isEqualTo("#/components/schemas/ApiResponse"));
    }

    @Test
    void leavesAnonymousOrProviderOperationUntouched() throws Exception {
        Operation operation = customize("providerWebhook");
        assertThat(operation.getExtensions()).isNullOrEmpty();
        assertThat(operation.getResponses()).isEmpty();
    }

    private Operation customize(String methodName) throws Exception {
        Method method = FixtureController.class.getDeclaredMethod(
                methodName, methodName.equals("managed") ? new Class<?>[] {CurrentUser.class}
                        : new Class<?>[0]);
        HandlerMethod handler = new HandlerMethod(new FixtureController(), method);
        return customizer.customize(new Operation().responses(new ApiResponses()), handler);
    }

    static final class FixtureController {
        @PreAuthorize("hasAnyAuthority('menu.read','menu.manage')")
        ApiResponse<String> managed(CurrentUser user) {
            return ApiResponse.success("ok");
        }

        ApiResponse<String> providerWebhook() {
            return ApiResponse.success("ok");
        }
    }
}
