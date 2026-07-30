package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.service.CustomerManagementAddressService;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerManagementAddressControllerTest {
    @Mock private CustomerManagementAddressService addressService;

    @Test
    void listsPolicyMappedAddressesAndRequiresCustomerRead() throws Exception {
        UUID customerId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("customer.read"), Set.of());
        ManagementCustomerAddressResponse masked = new ManagementCustomerAddressResponse(
                UUID.randomUUID(), "Home", "***", "***", "***", null, null, true);
        when(addressService.list(customerId, user)).thenReturn(List.of(masked));

        ApiResponse<List<ManagementCustomerAddressResponse>> response =
                new CustomerManagementAddressController(addressService).list(customerId, user);

        assertThat(response.data()).containsExactly(masked);
        verify(addressService).list(customerId, user);
        PreAuthorize permission = CustomerManagementAddressController.class.getDeclaredMethod(
                        "list", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(permission.value()).isEqualTo("hasAuthority('customer.read')");
    }
}
