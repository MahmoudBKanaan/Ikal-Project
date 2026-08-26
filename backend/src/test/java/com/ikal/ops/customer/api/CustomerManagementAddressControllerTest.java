package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.ApiResponse;
import com.ikal.ops.customer.dto.ManagementCustomerAddressResponse;
import com.ikal.ops.customer.service.CustomerManagementAddressService;
import com.ikal.ops.order.dto.DeliveryServiceabilityAssessment;
import com.ikal.ops.order.service.DeliveryServiceabilityService;
import com.ikal.ops.outlet.service.OutletService;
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
import org.springframework.web.bind.annotation.GetMapping;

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
                UUID.randomUUID(), "Home", null, null, null, null, null, null,
                "***", "***", "UNRESOLVED", "***",
                null, null, true);
        when(addressService.list(customerId, user)).thenReturn(List.of(masked));

        ApiResponse<List<ManagementCustomerAddressResponse>> response =
                new CustomerManagementAddressController(
                        addressService, org.mockito.Mockito.mock(DeliveryServiceabilityService.class),
                        org.mockito.Mockito.mock(OutletService.class))
                        .list(customerId, user);

        assertThat(response.data()).containsExactly(masked);
        verify(addressService).list(customerId, user);
        PreAuthorize permission = CustomerManagementAddressController.class.getDeclaredMethod(
                        "list", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(permission.value()).isEqualTo("hasAuthority('customer.read')");
    }

    @Test
    void assessesOnlyAnAddressVisibleToTheCustomerScope() throws Exception {
        UUID customerId = UUID.randomUUID();
        UUID addressId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        CurrentUser user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "manager",
                Set.of("customer.read"), Set.of());
        ManagementCustomerAddressResponse address = new ManagementCustomerAddressResponse(
                addressId, "Home", null, null, null, null, null, null,
                "Abha", "Al Nakheel", "UNRESOLVED", "Street 1", null, null, true);
        DeliveryServiceabilityService serviceability =
                org.mockito.Mockito.mock(DeliveryServiceabilityService.class);
        OutletService outlets = org.mockito.Mockito.mock(OutletService.class);
        DeliveryServiceabilityAssessment assessment =
                org.mockito.Mockito.mock(DeliveryServiceabilityAssessment.class);
        when(addressService.list(customerId, user)).thenReturn(List.of(address));
        when(serviceability.assess(customerId, outletId, addressId)).thenReturn(assessment);

        ApiResponse<DeliveryServiceabilityAssessment> response =
                new CustomerManagementAddressController(addressService, serviceability, outlets)
                        .assessServiceability(customerId, addressId, outletId, user);

        assertThat(response.data()).isSameAs(assessment);
        verify(outlets).getOutlet(outletId, user);
        verify(serviceability).assess(customerId, outletId, addressId);
        GetMapping mapping = CustomerManagementAddressController.class.getDeclaredMethod(
                        "assessServiceability", UUID.class, UUID.class, UUID.class,
                        CurrentUser.class)
                .getAnnotation(GetMapping.class);
        assertThat(mapping.value()).containsExactly(
                "/{id}/addresses/{addressId}/serviceability");
        PreAuthorize permission = CustomerManagementAddressController.class.getDeclaredMethod(
                        "assessServiceability", UUID.class, UUID.class, UUID.class,
                        CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(permission.value()).isEqualTo(
                "hasAuthority('customer.read') and hasAuthority('outlet.read')");
    }
}
