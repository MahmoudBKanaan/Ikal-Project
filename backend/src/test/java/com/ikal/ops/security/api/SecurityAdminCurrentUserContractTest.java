package com.ikal.ops.security.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Method;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;

class SecurityAdminCurrentUserContractTest {

    @Test
    void everySecurityAdminHandlerInjectsCurrentUser() {
        assertThat(SecurityController.class.getDeclaredMethods())
                .filteredOn(SecurityAdminCurrentUserContractTest::isRequestHandler)
                .allSatisfy(method -> assertThat(Arrays.asList(method.getParameterTypes()))
                        .as("%s must inject CurrentUser", method.getName())
                        .contains(CurrentUser.class));

        assertThat(AccountStatusController.class.getDeclaredMethods())
                .filteredOn(SecurityAdminCurrentUserContractTest::isRequestHandler)
                .allSatisfy(method -> assertThat(Arrays.asList(method.getParameterTypes()))
                        .as("%s must inject CurrentUser", method.getName())
                        .contains(CurrentUser.class));
    }

    private static boolean isRequestHandler(Method method) {
        return method.isAnnotationPresent(GetMapping.class)
                || method.isAnnotationPresent(PostMapping.class)
                || method.isAnnotationPresent(PatchMapping.class);
    }
}
