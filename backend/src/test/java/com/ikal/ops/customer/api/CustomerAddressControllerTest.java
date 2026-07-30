package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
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
                                  "city":"الرياض",
                                  "district":"الياسمين",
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
        assertThat(command.getValue().city()).isEqualTo("الرياض");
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
                                  "city":"Riyadh",
                                  "district":"Olaya",
                                  "addressLine":"King Fahd Road"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.label").value("Work"));

        verify(addressService).update(
                org.mockito.ArgumentMatchers.eq(addressId),
                any(UpdateCustomerAddressCommand.class), same(currentUser));
    }

    @Test
    void rejectsInvalidPayloadAndCoordinatesBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/customer/addresses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"label":" ","city":"Riyadh","district":"Olaya",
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
                                {"label":"Work","city":" ","district":"Olaya",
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
                                {"label":"Work","city":"Riyadh","district":"Olaya",
                                 "addressLine":"King Fahd Road"}
                                """))
                .andExpect(status().isBadRequest());

        verify(addressService, never()).update(any(), any(), any());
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
    }

    private CustomerAddress address(String label, boolean defaultAddress) {
        return new CustomerAddress(UUID.randomUUID(), label, "Riyadh", "Olaya",
                "King Fahd Road", new BigDecimal("24.713552"),
                new BigDecimal("46.675296"), defaultAddress);
    }
}
