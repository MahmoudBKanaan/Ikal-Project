package com.ikal.ops.content.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.content.service.PublicOfferService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class PublicOfferControllerTest {
    @Mock private PublicOfferService service;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicOfferController(service)).build();
    }

    @Test
    void forwardsEveryCartMenuItemToOfferEligibility() throws Exception {
        UUID wrap = UUID.randomUUID();
        UUID drink = UUID.randomUUID();
        when(service.list("LUQMA", PaginationRequest.of(0, 20), "en", List.of(wrap, drink)))
                .thenReturn(PageResponse.of(List.of(), PaginationRequest.of(0, 20), 0));

        mockMvc.perform(get("/api/v1/public/offers")
                        .param("brandCode", "LUQMA")
                        .param("page", "0")
                        .param("size", "20")
                        .param("menuItemId", wrap.toString(), drink.toString()))
                .andExpect(status().isOk());

        verify(service).list(
                "LUQMA", PaginationRequest.of(0, 20), "en", List.of(wrap, drink));
    }
}
