package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.security.dto.CustomerLoginResponse;
import com.ikal.ops.security.dto.CustomerPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginRequest;
import com.ikal.ops.security.dto.EmailPasswordLoginResponse;
import com.ikal.ops.security.dto.EmailPasswordRegistrationRequest;
import com.ikal.ops.security.dto.EmailPasswordRegistrationResponse;
import com.ikal.ops.security.service.AuthService;
import com.ikal.ops.security.service.BrowserSessionService;
import com.ikal.ops.security.service.LoginEndpointRateLimits;
import com.ikal.ops.common.context.ClientIpResolver;
import jakarta.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

class AuthControllerContractTest {

    @Test
    void exposesSkbAuthBasePathThroughRestController() {
        assertThat(AuthController.class.getAnnotation(RestController.class)).isNotNull();
        assertThat(AuthController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/auth");
    }

    @Test
    void exposesExactCorePostEndpointsAndNoAdditionalControllerMethods() {
        Map<String, Method> methods = Arrays.stream(AuthController.class.getDeclaredMethods())
                .filter(method -> method.getAnnotation(PostMapping.class) != null)
                .collect(Collectors.toMap(
                        method -> method.getAnnotation(PostMapping.class).value()[0],
                        method -> method));

        assertThat(methods.keySet()).containsExactlyInAnyOrder("/register", "/login", "/customer/login");
        assertRequestContract(methods.get("/register"), EmailPasswordRegistrationRequest.class, false);
        assertRequestContract(methods.get("/login"), EmailPasswordLoginRequest.class, true);
        assertRequestContract(methods.get("/customer/login"), CustomerPasswordLoginRequest.class, true);
    }

    @Test
    void controllerDependsOnlyOnAuthApplicationFacade() {
        assertThat(AuthController.class.getDeclaredConstructors()).hasSize(1);
        assertThat(AuthController.class.getDeclaredConstructors()[0].getParameterTypes())
                .isEqualTo(new Class<?>[] {
                        AuthService.class, ClientIpResolver.class, LoginEndpointRateLimits.class,
                        BrowserSessionService.class
                });
        assertThat(Arrays.stream(AuthController.class.getDeclaredFields())
                        .map(field -> field.getType())
                        .toArray(Class<?>[]::new))
                .isEqualTo(new Class<?>[] {
                        AuthService.class, ClientIpResolver.class, LoginEndpointRateLimits.class,
                        BrowserSessionService.class
                });
    }

    @Test
    void methodsReturnStandardApiResponseEnvelopesWithSafeAuthDtos() throws Exception {
        assertResponseContract(AuthController.class.getDeclaredMethod(
                "register", EmailPasswordRegistrationRequest.class), EmailPasswordRegistrationResponse.class);
        assertResponseContract(AuthController.class.getDeclaredMethod(
                "login", EmailPasswordLoginRequest.class, HttpServletRequest.class),
                EmailPasswordLoginResponse.class);
        assertResponseContract(AuthController.class.getDeclaredMethod(
                "customerLogin", CustomerPasswordLoginRequest.class, HttpServletRequest.class),
                CustomerLoginResponse.class);
    }

    private static void assertRequestContract(
            Method method, Class<?> requestType, boolean includesServletRequest) {
        assertThat(method).isNotNull();
        assertThat(method.getParameterTypes()).containsExactly(
                includesServletRequest
                        ? new Class<?>[] {requestType, HttpServletRequest.class}
                        : new Class<?>[] {requestType});
        assertThat(method.getParameters()[0].getAnnotation(RequestBody.class)).isNotNull();
        assertThat(method.getParameters()[0].getAnnotation(jakarta.validation.Valid.class)).isNotNull();
    }

    private static void assertResponseContract(Method method, Class<?> responseDto) {
        assertThat(method.getReturnType()).isEqualTo(ResponseEntity.class);
        ParameterizedType entityType = (ParameterizedType) method.getGenericReturnType();
        ParameterizedType envelopeType = (ParameterizedType) entityType.getActualTypeArguments()[0];
        assertThat(envelopeType.getRawType()).isEqualTo(ApiResponse.class);
        assertThat(envelopeType.getActualTypeArguments()).containsExactly(responseDto);
    }
}
