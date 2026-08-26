package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.dto.CustomerPaymentResponse;
import com.ikal.ops.customer.service.CustomerPaymentQueryService;
import com.ikal.ops.payment.domain.PaymentMethod;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.math.BigDecimal;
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

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class CustomerPaymentControllerTest {
    @Mock private CustomerPaymentQueryService service;
    @Mock private CurrentUserResolver currentUserResolver;
    private CurrentUser user;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        user = new CurrentUser(UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(user);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerPaymentController(service))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void returnsLatestCustomerSafePaymentProjection() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID paymentId = UUID.randomUUID();
        when(service.getLatestPayment(orderId, user)).thenReturn(new CustomerPaymentResponse(
                paymentId, orderId, "CAPTURED", "PM-458210", new BigDecimal("104.6000"),
                "SAR", PaymentMethod.MADA));

        mockMvc.perform(get("/api/v1/customer/orders/{id}/payment", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(paymentId.toString()))
                .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.status").value("CAPTURED"))
                .andExpect(jsonPath("$.data.providerReference").value("PM-458210"))
                .andExpect(jsonPath("$.data.amount").value(104.6))
                .andExpect(jsonPath("$.data.currency").value("SAR"))
                .andExpect(jsonPath("$.data.paymentMethod").value("MADA"));
        verify(service).getLatestPayment(orderId, user);
    }

    @Test
    void endpointRequiresAuthentication() throws Exception {
        PreAuthorize annotation = CustomerPaymentController.class
                .getDeclaredMethod("getPayment", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(annotation.value()).isEqualTo("isAuthenticated()");
    }
}
