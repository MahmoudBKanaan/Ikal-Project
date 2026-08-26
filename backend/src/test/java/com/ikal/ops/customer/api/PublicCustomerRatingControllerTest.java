package com.ikal.ops.customer.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.customer.dto.PublicCustomerRatingResponse;
import com.ikal.ops.customer.dto.PublicMenuItemRatingFeedResponse;
import com.ikal.ops.customer.service.PublicCustomerRatingQueryService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicCustomerRatingControllerTest {
    @Mock private PublicCustomerRatingQueryService ratings;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicCustomerRatingController(ratings))
                .build();
    }

    @Test
    void returnsApprovedRatingFeedAtTheMobileContractPath() throws Exception {
        UUID itemId = UUID.randomUUID();
        UUID ratingId = UUID.randomUUID();
        when(ratings.getForMenuItem(itemId, "en")).thenReturn(
                new PublicMenuItemRatingFeedResponse(
                        new BigDecimal("4.0"),
                        1,
                        Map.of(5, 0L, 4, 1L, 3, 0L, 2, 0L, 1, 0L),
                        List.of(new PublicCustomerRatingResponse(
                                ratingId, "محمد ا.", 4, "لذيذ", Instant.parse(
                                        "2026-08-16T12:00:00Z"), true))));

        mockMvc.perform(get("/api/v1/public/menu-items/{id}/ratings", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.average").value(4.0))
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.distribution.4").value(1))
                .andExpect(jsonPath("$.data.ratings[0].id").value(ratingId.toString()))
                .andExpect(jsonPath("$.data.ratings[0].verifiedPurchase").value(true));
    }

    @Test
    void rejectsMalformedMenuItemIdentifiers() throws Exception {
        mockMvc.perform(get("/api/v1/public/menu-items/not-a-uuid/ratings"))
                .andExpect(status().isBadRequest());
    }
}
