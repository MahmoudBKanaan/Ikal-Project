package com.ikal.ops.brand.api;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.brand.dto.PublicBrandContactResponse;
import com.ikal.ops.brand.service.BrandContactService;
import com.ikal.ops.common.context.RequestContextHolder;
import org.junit.jupiter.api.AfterEach;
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
class PublicBrandContactControllerTest {

    @Mock
    private BrandContactService contacts;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicBrandContactController(contacts)).build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void exposesPublicContactDestinationsWithoutManagementIdentifiers() throws Exception {
        when(contacts.getPublic("LUQMA")).thenReturn(new PublicBrandContactResponse(
                "LUQMA",
                "+966172268400",
                "hello.luqma@ikal.sa",
                "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
                "https://www.instagram.com/luqma.ikal",
                "https://www.tiktok.com/@luqma.ikal",
                "https://www.snapchat.com/add/luqma.ikal"));

        mockMvc.perform(get("/api/v1/public/brands/{brandCode}/contact", "LUQMA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.brandCode").value("LUQMA"))
                .andExpect(jsonPath("$.data.phone").value("+966172268400"))
                .andExpect(jsonPath("$.data.email").value("hello.luqma@ikal.sa"))
                .andExpect(jsonPath("$.data.googleMapsUrl").value(
                        "https://www.google.com/maps/search/?api=1&query=Luqma+Abha"))
                .andExpect(jsonPath("$.data.instagramUrl").value("https://www.instagram.com/luqma.ikal"))
                .andExpect(jsonPath("$.data.tiktokUrl").value("https://www.tiktok.com/@luqma.ikal"))
                .andExpect(jsonPath("$.data.snapchatUrl").value("https://www.snapchat.com/add/luqma.ikal"))
                .andExpect(jsonPath("$.data.id").doesNotExist())
                .andExpect(jsonPath("$.data.brandId").doesNotExist())
                .andExpect(jsonPath("$.data.version").doesNotExist());
        verify(contacts).getPublic("LUQMA");
    }
}
