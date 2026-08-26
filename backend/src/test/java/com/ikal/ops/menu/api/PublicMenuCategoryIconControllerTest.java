package com.ikal.ops.menu.api;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.menu.service.PublicMenuCategoryIconService;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class PublicMenuCategoryIconControllerTest {
    @Mock private PublicMenuCategoryIconService icons;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                new PublicMenuCategoryIconController(icons)).build();
    }

    @Test
    void exposesWebpIconWithImmutableCachePolicy() throws Exception {
        UUID categoryId = UUID.randomUUID();
        when(icons.content(categoryId)).thenReturn(
                new PublicMenuCategoryIconService.CategoryIconContent(
                        "image/webp", new byte[] {1, 2, 3}));

        mockMvc.perform(get("/api/v1/public/menu-categories/{id}/icon", categoryId)
                        .queryParam("v", UUID.randomUUID().toString()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/webp"))
                .andExpect(content().bytes(new byte[] {1, 2, 3}))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL,
                        "max-age=604800, public, immutable"));
    }
}
