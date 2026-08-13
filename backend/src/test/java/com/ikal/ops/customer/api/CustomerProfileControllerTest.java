package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.domain.CustomerStatus;
import com.ikal.ops.customer.dto.CustomerProfileResponse;
import com.ikal.ops.customer.service.CustomerProfileService;
import com.ikal.ops.customer.service.CustomerProfileImageService;
import com.ikal.ops.security.CurrentUser;
import java.lang.reflect.Method;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerProfileControllerTest {
    @Mock private CustomerProfileService profileService;
    @Mock private CustomerProfileImageService profileImageService;

    @Test
    void exposesAuthenticatedGetProfileEndpointUsingSafeEnvelope() throws Exception {
        CurrentUser user = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        CustomerProfileResponse profile = new CustomerProfileResponse(
                UUID.randomUUID(), "Customer", "+966500000042", null,
                CustomerStatus.ACTIVE, null, null, null, null);
        when(profileService.get(user)).thenReturn(profile);

        ApiResponse<CustomerProfileResponse> response =
                new CustomerProfileController(profileService, profileImageService).getProfile(user);

        assertThat(response.success()).isTrue();
        assertThat(response.data()).isSameAs(profile);
        verify(profileService).get(user);

        assertThat(CustomerProfileController.class.getAnnotation(RequestMapping.class).value())
                .containsExactly("/api/v1/customer/profile");
        Method endpoint = CustomerProfileController.class.getMethod("getProfile", CurrentUser.class);
        assertThat(endpoint.getAnnotation(GetMapping.class)).isNotNull();
        assertThat(endpoint.getAnnotation(PreAuthorize.class).value())
                .isEqualTo("isAuthenticated()");
    }
}
