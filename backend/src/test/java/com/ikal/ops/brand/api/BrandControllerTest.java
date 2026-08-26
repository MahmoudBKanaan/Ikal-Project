package com.ikal.ops.brand.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.BrandSearchQuery;
import com.ikal.ops.brand.dto.BrandSummary;
import com.ikal.ops.brand.dto.CreateBrandCommand;
import com.ikal.ops.brand.dto.CreateBrandRequest;
import com.ikal.ops.brand.dto.DeactivateBrandRequest;
import com.ikal.ops.brand.dto.UpdateBrandCommand;
import com.ikal.ops.brand.dto.UpdateBrandRequest;
import com.ikal.ops.brand.service.BrandService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class BrandControllerTest {

    @Mock
    private BrandService brandService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "brand-admin", Set.of("brand.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new BrandController(brandService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void createsBrandWithoutMandatoryLegalEntityAndReturnsCreated() throws Exception {
        UUID brandId = UUID.randomUUID();
        when(brandService.createBrand(any(CreateBrandCommand.class), any(CurrentUser.class)))
                .thenReturn(new BrandResponse(
                        brandId,
                        currentUser.ikalCompanyId(),
                        null,
                        "CheesyPal",
                        "تشيزي بال",
                        "CHEESYPAL",
                        BrandType.CASUAL_FAST_FOOD,
                        BrandPositioning.VALUE,
                        "Casual fast food",
                        "وجبات سريعة",
                        BrandStatus.ACTIVE,
                        0L));

        mockMvc.perform(post("/api/v1/brands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ikalCompanyId":"%s",
                                  "nameEn":"CheesyPal",
                                  "nameAr":"تشيزي بال",
                                  "brandCode":"CHEESYPAL",
                                  "brandType":"CASUAL_FAST_FOOD",
                                  "positioning":"VALUE",
                                  "descriptionEn":"Casual fast food",
                                  "descriptionAr":"وجبات سريعة"
                                }
                                """.formatted(currentUser.ikalCompanyId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(brandId.toString()))
                .andExpect(jsonPath("$.data.legalEntityId").doesNotExist())
                .andExpect(jsonPath("$.data.brandType").value("CASUAL_FAST_FOOD"))
                .andExpect(jsonPath("$.data.positioning").value("VALUE"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        ArgumentCaptor<CreateBrandCommand> command = ArgumentCaptor.forClass(CreateBrandCommand.class);
        verify(brandService).createBrand(command.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().ikalCompanyId()).isEqualTo(currentUser.ikalCompanyId());
        assertThat(command.getValue().legalEntityId()).isNull();
        assertThat(command.getValue().brandType()).isEqualTo(BrandType.CASUAL_FAST_FOOD);
    }

    @Test
    void rejectsInvalidCreateRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/brands")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ikalCompanyId":null,"nameEn":" ","nameAr":" ","brandCode":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(brandService, never()).createBrand(any(), any());
    }

    @Test
    void createEndpointRequiresBrandManageAuthority() throws Exception {
        PreAuthorize permission = BrandController.class
                .getDeclaredMethod("createBrand", CurrentUser.class, CreateBrandRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('brand.manage')");
    }

    @Test
    void updatesBrandLifecycleAndOptionalLegalEntityLink() throws Exception {
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        when(brandService.updateBrand(
                        org.mockito.ArgumentMatchers.eq(brandId),
                        any(UpdateBrandCommand.class),
                        org.mockito.ArgumentMatchers.same(currentUser)))
                .thenReturn(new BrandResponse(
                        brandId,
                        currentUser.ikalCompanyId(),
                        legalEntityId,
                        "CheesyPal Express",
                        "تشيزي بال إكسبرس",
                        "CHEESYPAL",
                        BrandType.CASUAL_FAST_FOOD,
                        BrandPositioning.VALUE,
                        "Updated concept",
                        "مفهوم محدث",
                        BrandStatus.INACTIVE,
                        0L));

        mockMvc.perform(patch("/api/v1/brands/{id}", brandId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nameEn":"CheesyPal Express",
                                  "nameAr":"تشيزي بال إكسبرس",
                                  "brandType":"CASUAL_FAST_FOOD",
                                  "positioning":"VALUE",
                                  "descriptionEn":"Updated concept",
                                  "descriptionAr":"مفهوم محدث",
                                  "status":"INACTIVE",
                                  "statusReason":"temporary relaunch preparation",
                                  "legalEntityId":"%s",
                                  "clearLegalEntity":false
                                }
                                """.formatted(legalEntityId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(brandId.toString()))
                .andExpect(jsonPath("$.data.legalEntityId").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data.nameEn").value("CheesyPal Express"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        ArgumentCaptor<UpdateBrandCommand> command = ArgumentCaptor.forClass(UpdateBrandCommand.class);
        verify(brandService).updateBrand(
                org.mockito.ArgumentMatchers.eq(brandId),
                command.capture(),
                org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().status()).isEqualTo(BrandStatus.INACTIVE);
        assertThat(command.getValue().statusReason()).isEqualTo("temporary relaunch preparation");
        assertThat(command.getValue().legalEntityId()).isEqualTo(legalEntityId);
        assertThat(command.getValue().clearLegalEntity()).isFalse();
    }

    @Test
    void rejectsInvalidUpdateBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/brands/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nameEn":" ","nameAr":" ","brandType":null}
                                """))
                .andExpect(status().isBadRequest());

        verify(brandService, never()).updateBrand(any(), any(), any());
    }

    @Test
    void rejectsMalformedBrandIdBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/brands/not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nameEn":"CheesyPal",
                                  "nameAr":"تشيزي بال",
                                  "brandType":"CASUAL_FAST_FOOD"
                                }
                                """))
                .andExpect(status().isBadRequest());

        verify(brandService, never()).updateBrand(any(), any(), any());
    }

    @Test
    void updateEndpointRequiresBrandManageAuthority() throws Exception {
        PreAuthorize permission = BrandController.class
                .getDeclaredMethod("updateBrand", UUID.class, CurrentUser.class, UpdateBrandRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('brand.manage')");
    }

    @Test
    void getsBrandByIdUsingAuthenticatedUser() throws Exception {
        UUID brandId = UUID.randomUUID();
        when(brandService.getBrand(brandId, currentUser))
                .thenReturn(new BrandResponse(
                        brandId,
                        currentUser.ikalCompanyId(),
                        null,
                        "Luqma",
                        "لقمة",
                        "LUQMA",
                        BrandType.ONLINE_ORDERING_RESTAURANT,
                        BrandPositioning.PREMIUM,
                        null,
                        null,
                        BrandStatus.ACTIVE,
                        0L));

        mockMvc.perform(get("/api/v1/brands/{id}", brandId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(brandId.toString()))
                .andExpect(jsonPath("$.data.legalEntityId").doesNotExist())
                .andExpect(jsonPath("$.data.nameEn").value("Luqma"))
                .andExpect(jsonPath("$.data.brandType").value("ONLINE_ORDERING_RESTAURANT"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(brandService).getBrand(brandId, currentUser);
    }

    @Test
    void rejectsMalformedBrandIdOnGetBeforeCallingService() throws Exception {
        mockMvc.perform(get("/api/v1/brands/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(brandService, never()).getBrand(any(), any());
    }

    @Test
    void getByIdEndpointRequiresBrandReadAuthority() throws Exception {
        PreAuthorize permission = BrandController.class
                .getDeclaredMethod("getBrand", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('brand.read')");
    }

    @Test
    void searchesBrandsUsingAllKnowledgeBaseFilters() throws Exception {
        UUID companyId = currentUser.ikalCompanyId();
        UUID legalEntityId = UUID.randomUUID();
        UUID firstBrandId = UUID.randomUUID();
        UUID secondBrandId = UUID.randomUUID();
        when(brandService.searchBrandSummaries(any(BrandSearchQuery.class),
                        org.mockito.ArgumentMatchers.same(currentUser)))
                .thenReturn(List.of(
                        summary(firstBrandId, companyId, legalEntityId, "CheesyPal", "CHEESYPAL"),
                        summary(secondBrandId, companyId, legalEntityId, "Luqma", "LUQMA")));

        mockMvc.perform(get("/api/v1/brands")
                        .param("ikalCompanyId", companyId.toString())
                        .param("legalEntityId", legalEntityId.toString())
                        .param("brandType", "CASUAL_FAST_FOOD")
                        .param("positioning", "VALUE")
                        .param("status", "ACTIVE")
                        .param("query", "  food  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].id").value(firstBrandId.toString()))
                .andExpect(jsonPath("$.data[1].id").value(secondBrandId.toString()))
                .andExpect(jsonPath("$.data[0].legalEntityId").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data[0].legalEntityNameEn").value("Ikal Foods LLC"));

        ArgumentCaptor<BrandSearchQuery> query = ArgumentCaptor.forClass(BrandSearchQuery.class);
        verify(brandService).searchBrandSummaries(query.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(query.getValue().ikalCompanyId()).isEqualTo(companyId);
        assertThat(query.getValue().legalEntityId()).isEqualTo(legalEntityId);
        assertThat(query.getValue().brandType()).isEqualTo(BrandType.CASUAL_FAST_FOOD);
        assertThat(query.getValue().positioning()).isEqualTo(BrandPositioning.VALUE);
        assertThat(query.getValue().status()).isEqualTo(BrandStatus.ACTIVE);
        assertThat(query.getValue().query()).isEqualTo("food");
    }

    @Test
    void rejectsSearchWithoutRequiredCompanyId() throws Exception {
        mockMvc.perform(get("/api/v1/brands")).andExpect(status().isBadRequest());

        verify(brandService, never()).searchBrandSummaries(any(), any());
    }

    @Test
    void searchEndpointRequiresBrandReadAuthority() throws Exception {
        PreAuthorize permission = BrandController.class
                .getDeclaredMethod(
                        "searchBrands",
                        CurrentUser.class,
                        UUID.class,
                        UUID.class,
                        BrandType.class,
                        BrandPositioning.class,
                        BrandStatus.class,
                        String.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('brand.read')");
    }

    @Test
    void activatesBrandUsingAuthenticatedUser() throws Exception {
        UUID brandId = UUID.randomUUID();
        when(brandService.activateBrand(brandId, currentUser))
                .thenReturn(response(brandId, currentUser.ikalCompanyId(), null, "SHabab", "SHABAB"));

        mockMvc.perform(post("/api/v1/brands/{id}/activate", brandId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(brandId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(brandService).activateBrand(brandId, currentUser);
    }

    @Test
    void rejectsMalformedBrandIdOnActivateBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/brands/not-a-uuid/activate"))
                .andExpect(status().isBadRequest());

        verify(brandService, never()).activateBrand(any(), any());
    }

    @Test
    void activateEndpointRequiresBrandManageAuthority() throws Exception {
        PreAuthorize permission = BrandController.class
                .getDeclaredMethod("activateBrand", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('brand.manage')");
    }

    @Test
    void deactivatesBrandWithValidatedReasonAndAuthenticatedUser() throws Exception {
        UUID brandId = UUID.randomUUID();
        BrandResponse inactive = new BrandResponse(
                brandId,
                currentUser.ikalCompanyId(),
                null,
                "SHabab",
                "شباب",
                "SHABAB",
                BrandType.GENERAL_RESTAURANT,
                BrandPositioning.CORE,
                null,
                null,
                BrandStatus.INACTIVE,
                0L);
        when(brandService.deactivateBrand(brandId, "temporary closure", currentUser))
                .thenReturn(inactive);

        mockMvc.perform(post("/api/v1/brands/{id}/deactivate", brandId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":"temporary closure"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(brandId.toString()))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        verify(brandService).deactivateBrand(brandId, "temporary closure", currentUser);
    }

    @Test
    void rejectsBlankDeactivationReasonBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/brands/{id}/deactivate", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"reason":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(brandService, never()).deactivateBrand(any(), any(), any());
    }

    @Test
    void deactivateEndpointRequiresBrandManageAuthority() throws Exception {
        PreAuthorize permission = BrandController.class
                .getDeclaredMethod(
                        "deactivateBrand", UUID.class, CurrentUser.class, DeactivateBrandRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('brand.manage')");
    }

    private static BrandResponse response(
            UUID id, UUID companyId, UUID legalEntityId, String nameEn, String code) {
        return new BrandResponse(
                id,
                companyId,
                legalEntityId,
                nameEn,
                nameEn + " AR",
                code,
                BrandType.CASUAL_FAST_FOOD,
                BrandPositioning.VALUE,
                null,
                null,
                BrandStatus.ACTIVE,
                0L);
    }

    private static BrandSummary summary(
            UUID id, UUID companyId, UUID legalEntityId, String nameEn, String code) {
        return new BrandSummary(
                id,
                companyId,
                legalEntityId,
                "Ikal Foods LLC",
                "شركة إكال للأغذية",
                nameEn,
                nameEn + " AR",
                code,
                BrandStatus.ACTIVE);
    }
}
