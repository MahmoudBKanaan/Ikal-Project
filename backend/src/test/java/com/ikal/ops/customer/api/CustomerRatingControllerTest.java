package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.domain.CustomerRating;
import com.ikal.ops.customer.domain.RatingStatus;
import com.ikal.ops.customer.dto.CreateCustomerRatingCommand;
import com.ikal.ops.customer.dto.CreateCustomerRatingRequest;
import com.ikal.ops.customer.dto.CustomerRatingResponse;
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
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class CustomerRatingControllerTest {
    @Mock private CustomerRatingService ratingService;
    @Mock private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "customer", Set.of(), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser())
                .thenReturn(currentUser);
        mockMvc = MockMvcBuilders.standaloneSetup(new CustomerRatingController(ratingService))
                .setCustomArgumentResolvers(
                        new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void createsArabicRatingForOrderInPathAndReturnsModerationStatus() throws Exception {
        UUID orderId = UUID.randomUUID();
        UUID menuItemId = UUID.randomUUID();
        CustomerRating rating = new CustomerRating(
                UUID.randomUUID(), orderId, menuItemId, 5, "تجربة ممتازة وطعام لذيذ");
        when(ratingService.create(any(CreateCustomerRatingCommand.class), same(currentUser)))
                .thenReturn(rating);

        mockMvc.perform(post("/api/v1/customer/orders/{id}/rating", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "menuItemId":"%s",
                                  "rating":5,
                                  "comment":"تجربة ممتازة وطعام لذيذ"
                                }
                                """.formatted(menuItemId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.orderId").value(orderId.toString()))
                .andExpect(jsonPath("$.data.menuItemId").value(menuItemId.toString()))
                .andExpect(jsonPath("$.data.rating").value(5))
                .andExpect(jsonPath("$.data.status").value("PENDING_MODERATION"));

        ArgumentCaptor<CreateCustomerRatingCommand> command =
                ArgumentCaptor.forClass(CreateCustomerRatingCommand.class);
        verify(ratingService).create(command.capture(), same(currentUser));
        assertThat(command.getValue().orderId()).isEqualTo(orderId);
        assertThat(command.getValue().menuItemId()).isEqualTo(menuItemId);
        assertThat(command.getValue().comment()).isEqualTo("تجربة ممتازة وطعام لذيذ");
    }

    @Test
    void acceptsOrderLevelRatingWithoutMenuItemOrComment() throws Exception {
        UUID orderId = UUID.randomUUID();
        CustomerRating rating = new CustomerRating(
                UUID.randomUUID(), orderId, null, 4, null);
        when(ratingService.create(any(CreateCustomerRatingCommand.class), same(currentUser)))
                .thenReturn(rating);

        mockMvc.perform(post("/api/v1/customer/orders/{id}/rating", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":4}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.rating").value(4))
                .andExpect(jsonPath("$.data.status").value("APPROVED"))
                .andExpect(jsonPath("$.data.menuItemId").doesNotExist());
    }

    @Test
    void rejectsMissingOrOutOfRangeRatingBeforeServiceCall() throws Exception {
        mockMvc.perform(post("/api/v1/customer/orders/{id}/rating", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":6}"))
                .andExpect(status().isBadRequest());

        verify(ratingService, never()).create(any(), any());
    }

    @Test
    void rejectsMalformedOrderIdBeforeServiceCall() throws Exception {
        mockMvc.perform(post("/api/v1/customer/orders/not-a-uuid/rating")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rating\":5}"))
                .andExpect(status().isBadRequest());

        verify(ratingService, never()).create(any(), any());
    }

    @Test
    void endpointRequiresAuthenticationAndResponseHidesOwnershipInternals() throws Exception {
        PreAuthorize security = CustomerRatingController.class.getDeclaredMethod(
                        "create", UUID.class, CurrentUser.class,
                        CreateCustomerRatingRequest.class)
                .getAnnotation(PreAuthorize.class);
        assertThat(security.value()).isEqualTo("isAuthenticated()");
        assertThat(CustomerRatingResponse.class.getRecordComponents())
                .extracting(java.lang.reflect.RecordComponent::getName)
                .contains("status")
                .doesNotContain("customerId", "createdBy", "updatedBy", "deletedAt", "version");
        assertThat(RatingStatus.PENDING_MODERATION.name()).isEqualTo("PENDING_MODERATION");
    }
}
