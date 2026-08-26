package com.ikal.ops.brand.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.brand.dto.BrandContactResponse;
import com.ikal.ops.brand.dto.UpsertBrandContactRequest;
import com.ikal.ops.brand.service.BrandContactService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

@Tag("integration")
@ExtendWith(MockitoExtension.class)
class BrandContactControllerTest {

    @Mock
    private BrandContactService contacts;

    @Mock
    private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;
    private UUID brandId;

    @BeforeEach
    void setUp() {
        brandId = UUID.fromString("00000000-0000-0000-0000-000000000104");
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "brand-admin", Set.of("brand.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new BrandContactController(contacts))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .setValidator(validator)
                .build();
    }

    @Test
    void readsManagedContact() throws Exception {
        when(contacts.get(eq(brandId), any(CurrentUser.class))).thenReturn(response());

        mockMvc.perform(get("/api/v1/brands/{brandId}/contact", brandId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.brandCode").value("LUQMA"))
                .andExpect(jsonPath("$.data.phone").value("+966172268400"))
                .andExpect(jsonPath("$.data.email").value("hello.luqma@ikal.sa"));
        verify(contacts).get(brandId, currentUser);
    }

    @Test
    void upsertsManagedContact() throws Exception {
        when(contacts.upsert(eq(brandId), any(UpsertBrandContactRequest.class), any(CurrentUser.class)))
                .thenReturn(response());

        mockMvc.perform(put("/api/v1/brands/{brandId}/contact", brandId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "phone":"+966172268400",
                                  "email":"hello.luqma@ikal.sa",
                                  "googleMapsUrl":"https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
                                  "instagramUrl":"https://www.instagram.com/luqma.ikal",
                                  "tiktokUrl":"https://www.tiktok.com/@luqma.ikal",
                                  "snapchatUrl":"https://www.snapchat.com/add/luqma.ikal"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.brandCode").value("LUQMA"));
        verify(contacts).upsert(eq(brandId), any(UpsertBrandContactRequest.class), eq(currentUser));
    }

    @Test
    void rejectsBlankUpsertBeforeService() throws Exception {
        mockMvc.perform(put("/api/v1/brands/{brandId}/contact", brandId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone":" ","email":" ","googleMapsUrl":" ","instagramUrl":" ","tiktokUrl":" ","snapchatUrl":" "}
                                """))
                .andExpect(status().isBadRequest());
        verify(contacts, never()).upsert(any(), any(), any());
    }

    private BrandContactResponse response() {
        return new BrandContactResponse(
                UUID.fromString("00000000-0000-4000-8000-000000000301"),
                brandId,
                "LUQMA",
                "+966172268400",
                "hello.luqma@ikal.sa",
                "https://www.google.com/maps/search/?api=1&query=Luqma+Abha",
                "https://www.instagram.com/luqma.ikal",
                "https://www.tiktok.com/@luqma.ikal",
                "https://www.snapchat.com/add/luqma.ikal",
                Instant.parse("2026-08-17T08:00:00Z"),
                0L);
    }
}
