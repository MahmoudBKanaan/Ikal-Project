package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.CreateCustomerAddressCommand;
import com.ikal.ops.customer.dto.CustomerAddressResponse;
import com.ikal.ops.customer.dto.UpdateCustomerAddressCommand;
import com.ikal.ops.customer.service.CustomerAddressService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerAddressControllerTest {
    @Mock private CustomerAddressService addressService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser())
                .thenReturn(currentUser);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerAddressController(addressService))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsOnlyAddressesReturnedForCurrentCustomerUsingSafeResponse() throws Exception {
        CustomerAddress address = address("Home", true);
        when(addressService.list(currentUser)).thenReturn(List.of(address));

        mockMvc.perform(get("/api/v1/customer/addresses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].label").value("Home"))
                .andExpect(jsonPath("$.data[0].defaultAddress").value(true))
                .andExpect(jsonPath("$.data[0].customerId").doesNotExist())
                .andExpect(jsonPath("$.data[0].deletedAt").doesNotExist());

        verify(addressService).list(currentUser);
        assertThat(CustomerAddressResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .doesNotContain("customerId", "createdBy", "updatedBy", "deletedAt", "version");
    }

    @Test
    void createsArabicAddressForCurrentCustomer() throws Exception {
        when(addressService.create(any(CreateCustomerAddressCommand.class), same(currentUser)))
                .thenReturn(address("المنزل", true));

        mockMvc.perform(post("/api/v1/customer/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label":"المنزل",
                                  "cityId":"13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6",
                                  "neighborhoodId":"6cf7c329-32d0-56fe-83e0-ce9329806a3e",
                                  "addressLine":"شارع أنس بن مالك",
                                  "latitude":24.713552,
                                  "longitude":46.675296
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.label").value("المنزل"));

        ArgumentCaptor<CreateCustomerAddressCommand> command =
                ArgumentCaptor.forClass(CreateCustomerAddressCommand.class);
        verify(addressService).create(command.capture(), same(currentUser));
        assertThat(command.getValue().cityId())
                .isEqualTo(UUID.fromString("13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6"));
        assertThat(command.getValue().neighborhoodId())
                .isEqualTo(UUID.fromString("6cf7c329-32d0-56fe-83e0-ce9329806a3e"));
    }

    @Test
    void patchesAddressSelectedByIdForCurrentCustomer() throws Exception {
        UUID addressId = UUID.randomUUID();
        when(addressService.update(
                org.mockito.ArgumentMatchers.eq(addressId),
                any(UpdateCustomerAddressCommand.class), same(currentUser)))
                .thenReturn(address("Work", false));

        mockMvc.perform(patch("/api/v1/customer/addresses/{id}", addressId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "label":"Work",
                                  "cityId":"13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6",
                                  "neighborhoodId":"1d9e6f21-d7d0-5475-a2bd-0457381d9dbd",
                                  "addressLine":"King Fahd Road",
                                  "latitude":24.713552,
                                  "longitude":46.675296
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Work"));

        verify(addressService).update(
                org.mockito.ArgumentMatchers.eq(addressId),
                any(UpdateCustomerAddressCommand.class), same(currentUser));
    }

    @Test
    void rejectsArbitraryCityTextInsteadOfCanonicalIds() throws Exception {
        mockMvc.perform(post("/api/v1/customer/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Home","city":"Riyadh","district":"Olaya",
                                 "addressLine":"Road"}
                                """))
                .andExpect(status().isBadRequest());
        verify(addressService, never()).create(any(), any());
    }

    @Test
    void rejectsCreateAndUpdateWithoutRequiredGpsCoordinates() throws Exception {
        String payload = """
                {"label":"Home","cityId":"13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6",
                 "neighborhoodId":"1d9e6f21-d7d0-5475-a2bd-0457381d9dbd",
                 "addressLine":"Road"}
                """;

        mockMvc.perform(post("/api/v1/customer/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());
        mockMvc.perform(patch("/api/v1/customer/addresses/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest());

        verify(addressService, never()).create(any(), any());
        verify(addressService, never()).update(any(), any(), any());
    }

    @Test
    void rejectsInvalidPayloadAndCoordinatesBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/customer/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":" ","cityId":"13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6",
                                 "neighborhoodId":"1d9e6f21-d7d0-5475-a2bd-0457381d9dbd",
                                 "addressLine":"Road","latitude":91}
                                """))
                .andExpect(status().isBadRequest());

        verify(addressService, never()).create(any(), any());
    }

    @Test
    void rejectsInvalidPatchBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/addresses/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Work","cityId":"13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6",
                                 "neighborhoodId":"1d9e6f21-d7d0-5475-a2bd-0457381d9dbd",
                                 "addressLine":"Road","longitude":181}
                                """))
                .andExpect(status().isBadRequest());

        verify(addressService, never()).update(any(), any(), any());
    }

    @Test
    void rejectsMalformedAddressIdBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/customer/addresses/not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":"Work","cityId":"13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6",
                                 "neighborhoodId":"1d9e6f21-d7d0-5475-a2bd-0457381d9dbd",
                                 "addressLine":"King Fahd Road"}
                                """))
                .andExpect(status().isBadRequest());

        verify(addressService, never()).update(any(), any(), any());
    }

    @Test
    void makesSelectedAddressDefaultForCurrentCustomer() throws Exception {
        UUID addressId = UUID.randomUUID();
        when(addressService.makeDefault(addressId, currentUser))
                .thenReturn(address("Work", true));

        mockMvc.perform(post("/api/v1/customer/addresses/{id}/default", addressId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Work"))
                .andExpect(jsonPath("$.data.defaultAddress").value(true));

        verify(addressService).makeDefault(addressId, currentUser);
    }

    @Test
    void deletesSelectedAddressForCurrentCustomer() throws Exception {
        UUID addressId = UUID.randomUUID();

        mockMvc.perform(delete("/api/v1/customer/addresses/{id}", addressId))
                .andExpect(status().isNoContent());

        verify(addressService).delete(addressId, currentUser);
    }

    @Test
    void rejectsMalformedAddressIdOnDefaultAndDeleteBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/customer/addresses/not-a-uuid/default"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(delete("/api/v1/customer/addresses/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(addressService, never()).makeDefault(any(), any());
        verify(addressService, never()).delete(any(), any());
    }

    @Test
    void allAddressEndpointsRequireAuthentication() throws Exception {
        assertThat(CustomerAddressController.class.getDeclaredMethod("list", CurrentUser.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerAddressController.class.getDeclaredMethod(
                        "create", CurrentUser.class,
                        com.ikal.ops.customer.dto.CreateCustomerAddressRequest.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerAddressController.class.getDeclaredMethod(
                        "update", UUID.class, CurrentUser.class,
                        com.ikal.ops.customer.dto.UpdateCustomerAddressRequest.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerAddressController.class.getDeclaredMethod(
                        "makeDefault", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerAddressController.class.getDeclaredMethod(
                        "delete", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
    }

    private CustomerAddress address(String label, boolean defaultAddress) {
        return new CustomerAddress(UUID.randomUUID(), label, "Riyadh", "Olaya",
                "King Fahd Road", new BigDecimal("24.713552"),
                new BigDecimal("46.675296"), defaultAddress);
    }
}
