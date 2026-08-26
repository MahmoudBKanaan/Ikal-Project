package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.dto.CustomerRatingEligibilityResponse;
import com.ikal.ops.customer.service.CustomerRatingService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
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
class CustomerRatingEligibilityControllerTest {
    @Mock private CustomerRatingService ratingService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerRatingEligibilityController(ratingService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void returnsServerResolvedEligibilityForTheRequestedMenuItem() throws Exception {
        UUID menuItemId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        when(ratingService.eligibility(menuItemId, currentUser))
                .thenReturn(new CustomerRatingEligibilityResponse(true, orderId, menuItemId, false));

        mockMvc.perform(get("/api/v1/customer/rating-eligibility").param("menuItemId", menuItemId.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.eligible").value(true))
                .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.menuItemId").value(menuItemId.toString()))
                .andExpect(jsonPath("$.data.alreadyRated").value(false));

        verify(ratingService).eligibility(menuItemId, currentUser);
    }

    @Test
    void rejectsMissingMenuItemIdBeforeServiceCall() throws Exception {
        mockMvc.perform(get("/api/v1/customer/rating-eligibility")).andExpect(status().isBadRequest());
    }

    @Test
    void endpointRequiresAuthentication() throws Exception {
        PreAuthorize security = CustomerRatingEligibilityController.class
                .getDeclaredMethod("eligibility", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(security.value()).isEqualTo("isAuthenticated()");
    }
}
