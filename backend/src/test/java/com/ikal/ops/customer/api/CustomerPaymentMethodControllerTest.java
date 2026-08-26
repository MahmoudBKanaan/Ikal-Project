package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.domain.CustomerPaymentCardBrand;
import com.ikal.ops.customer.domain.CustomerPaymentMethod;
import com.ikal.ops.customer.service.CustomerPaymentMethodService;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerPaymentMethodControllerTest {
    @Mock private CustomerPaymentMethodService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(),
                "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerPaymentMethodController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void listsOnlySafeMaskedMetadata() throws Exception {
        when(service.list(user)).thenReturn(List.of(method(true)));

        mockMvc.perform(get("/api/v1/customer/payment-methods"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].cardBrand").value("MADA"))
                .andExpect(jsonPath("$.data[0].maskedNumber").value("•••• 4242"))
                .andExpect(jsonPath("$.data[0].defaultMethod").value(true))
                .andExpect(jsonPath("$.data[0].provider").doesNotExist())
                .andExpect(jsonPath("$.data[0].providerPaymentMethodId").doesNotExist());
    }

    @Test
    void defaultsAndDeletesByServerResolvedCustomer() throws Exception {
        UUID id = UUID.randomUUID();
        when(service.makeDefault(id, user)).thenReturn(method(true));

        mockMvc.perform(put("/api/v1/customer/payment-methods/{id}/default", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.defaultMethod").value(true));
        mockMvc.perform(delete("/api/v1/customer/payment-methods/{id}", id))
                .andExpect(status().isNoContent());

        verify(service).makeDefault(id, user);
        verify(service).delete(id, user);
    }

    @Test
    void everyEndpointRequiresAuthentication() throws Exception {
        assertThat(CustomerPaymentMethodController.class
                .getDeclaredMethod("list", CurrentUser.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerPaymentMethodController.class
                .getDeclaredMethod("makeDefault", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerPaymentMethodController.class
                .getDeclaredMethod("delete", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class).value()).isEqualTo("isAuthenticated()");
    }

    private CustomerPaymentMethod method(boolean defaultMethod) {
        return new CustomerPaymentMethod(user.ikalCompanyId(), UUID.randomUUID(), "MOYASAR",
                "pm_01JTEST", PaymentMethod.MADA, CustomerPaymentCardBrand.MADA,
                "4242", 8, 2029, defaultMethod);
    }
}
