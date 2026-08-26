package com.ikal.ops.kitchen.api;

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

import com.ikal.ops.kitchen.domain.BrandKitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.domain.KitchenType;
import com.ikal.ops.kitchen.dto.BrandKitchenResponse;
import com.ikal.ops.kitchen.dto.CreateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.CreateBrandKitchenRequest;
import com.ikal.ops.kitchen.dto.CreateKitchenCommand;
import com.ikal.ops.kitchen.dto.CreateKitchenRequest;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenSearchQuery;
import com.ikal.ops.kitchen.dto.UpdateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.UpdateBrandKitchenRequest;
import com.ikal.ops.kitchen.dto.UpdateKitchenCommand;
import com.ikal.ops.kitchen.dto.UpdateKitchenRequest;
import com.ikal.ops.kitchen.service.KitchenService;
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
class KitchenControllerTest {

    @Mock
    private KitchenService kitchenService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "kitchen-admin", Set.of("kitchen.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new KitchenController(kitchenService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void createsKitchenForRequiredOutletAndReturnsCreated() throws Exception {
        UUID kitchenId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        when(kitchenService.createKitchen(any(CreateKitchenCommand.class), any(CurrentUser.class)))
                .thenReturn(new KitchenResponse(
                        kitchenId,
                        currentUser.ikalCompanyId(),
                        outletId,
                        "Main Kitchen",
                        "المطبخ الرئيسي",
                        KitchenType.BRAND_KITCHEN,
                        3,
                        KitchenStatus.ACTIVE,
                        0L));

        mockMvc.perform(post("/api/v1/kitchens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ikalCompanyId":"%s",
                                  "outletId":"%s",
                                  "nameEn":"Main Kitchen",
                                  "nameAr":"المطبخ الرئيسي",
                                  "kitchenType":"BRAND_KITCHEN",
                                  "capacityLevel":3
                                }
                                """.formatted(currentUser.ikalCompanyId(), outletId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(kitchenId.toString()))
                .andExpect(jsonPath("$.data.outletId").value(outletId.toString()))
                .andExpect(jsonPath("$.data.kitchenType").value("BRAND_KITCHEN"))
                .andExpect(jsonPath("$.data.capacityLevel").value(3))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        ArgumentCaptor<CreateKitchenCommand> command = ArgumentCaptor.forClass(CreateKitchenCommand.class);
        verify(kitchenService).createKitchen(command.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().outletId()).isEqualTo(outletId);
        assertThat(command.getValue().capacityLevel()).isEqualTo(3);
    }

    @Test
    void rejectsInvalidCreateRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/kitchens")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ikalCompanyId":null,"outletId":null,"nameEn":" ","nameAr":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(kitchenService, never()).createKitchen(any(), any());
    }

    @Test
    void createEndpointRequiresKitchenManageAuthority() throws Exception {
        PreAuthorize permission = KitchenController.class
                .getDeclaredMethod("createKitchen", CurrentUser.class, CreateKitchenRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('kitchen.manage')");
    }

    @Test
    void assignsBrandToKitchenAndReturnsCreated() throws Exception {
        UUID assignmentId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        when(kitchenService.linkBrandToKitchen(
                        any(CreateBrandKitchenCommand.class), any(CurrentUser.class)))
                .thenReturn(new BrandKitchenResponse(
                        assignmentId, brandId, kitchenId, BrandKitchenStatus.ACTIVE));

        mockMvc.perform(post("/api/v1/kitchens/brand-assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"brandId":"%s","kitchenId":"%s"}
                                """.formatted(brandId, kitchenId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(assignmentId.toString()))
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.kitchenId").value(kitchenId.toString()))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        ArgumentCaptor<CreateBrandKitchenCommand> command =
                ArgumentCaptor.forClass(CreateBrandKitchenCommand.class);
        verify(kitchenService).linkBrandToKitchen(
                command.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().brandId()).isEqualTo(brandId);
        assertThat(command.getValue().kitchenId()).isEqualTo(kitchenId);
    }

    @Test
    void rejectsBrandKitchenAssignmentWithoutRequiredIds() throws Exception {
        mockMvc.perform(post("/api/v1/kitchens/brand-assignments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(kitchenService, never()).linkBrandToKitchen(any(), any());
    }

    @Test
    void brandKitchenAssignmentRequiresKitchenManageAuthority() throws Exception {
        PreAuthorize permission = KitchenController.class
                .getDeclaredMethod(
                        "assignBrandToKitchen", CurrentUser.class, CreateBrandKitchenRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('kitchen.manage')");
    }

    @Test
    void deactivatesBrandKitchenAssignment() throws Exception {
        UUID assignmentId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID kitchenId = UUID.randomUUID();
        when(kitchenService.updateBrandKitchen(
                        org.mockito.ArgumentMatchers.eq(assignmentId),
                        any(UpdateBrandKitchenCommand.class),
                        any(CurrentUser.class)))
                .thenReturn(new BrandKitchenResponse(
                        assignmentId, brandId, kitchenId, BrandKitchenStatus.INACTIVE));

        mockMvc.perform(patch("/api/v1/kitchens/brand-assignments/{id}", assignmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"INACTIVE","statusReason":"Temporarily paused"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(assignmentId.toString()))
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.kitchenId").value(kitchenId.toString()))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        ArgumentCaptor<UpdateBrandKitchenCommand> command =
                ArgumentCaptor.forClass(UpdateBrandKitchenCommand.class);
        verify(kitchenService).updateBrandKitchen(
                org.mockito.ArgumentMatchers.eq(assignmentId),
                command.capture(),
                org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().status()).isEqualTo(BrandKitchenStatus.INACTIVE);
        assertThat(command.getValue().statusReason()).isEqualTo("Temporarily paused");
    }

    @Test
    void rejectsBrandKitchenUpdateWithoutStatus() throws Exception {
        UUID assignmentId = UUID.randomUUID();

        mockMvc.perform(patch("/api/v1/kitchens/brand-assignments/{id}", assignmentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());

        verify(kitchenService, never()).updateBrandKitchen(any(), any(), any());
    }

    @Test
    void brandKitchenUpdateRequiresKitchenManageAuthority() throws Exception {
        PreAuthorize permission = KitchenController.class
                .getDeclaredMethod(
                        "updateBrandKitchenAssignment",
                        UUID.class,
                        CurrentUser.class,
                        UpdateBrandKitchenRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('kitchen.manage')");
    }

    @Test
    void updatesKitchenAndReturnsUpdatedRepresentation() throws Exception {
        UUID kitchenId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        when(kitchenService.updateKitchen(
                        org.mockito.ArgumentMatchers.eq(kitchenId),
                        any(UpdateKitchenCommand.class),
                        any(CurrentUser.class)))
                .thenReturn(new KitchenResponse(
                        kitchenId,
                        currentUser.ikalCompanyId(),
                        outletId,
                        "Production Kitchen",
                        "Updated Arabic Name",
                        KitchenType.SHARED_KITCHEN,
                        5,
                        KitchenStatus.INACTIVE,
                        0L));

        mockMvc.perform(patch("/api/v1/kitchens/{id}", kitchenId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nameEn":"Production Kitchen",
                                  "nameAr":"Updated Arabic Name",
                                  "kitchenType":"SHARED_KITCHEN",
                                  "capacityLevel":5,
                                  "status":"INACTIVE",
                                  "statusReason":"Scheduled maintenance"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(kitchenId.toString()))
                .andExpect(jsonPath("$.data.nameEn").value("Production Kitchen"))
                .andExpect(jsonPath("$.data.kitchenType").value("SHARED_KITCHEN"))
                .andExpect(jsonPath("$.data.capacityLevel").value(5))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        ArgumentCaptor<UpdateKitchenCommand> command = ArgumentCaptor.forClass(UpdateKitchenCommand.class);
        verify(kitchenService).updateKitchen(
                org.mockito.ArgumentMatchers.eq(kitchenId),
                command.capture(),
                org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().nameEn()).isEqualTo("Production Kitchen");
        assertThat(command.getValue().kitchenType()).isEqualTo(KitchenType.SHARED_KITCHEN);
        assertThat(command.getValue().status()).isEqualTo(KitchenStatus.INACTIVE);
        assertThat(command.getValue().statusReason()).isEqualTo("Scheduled maintenance");
    }

    @Test
    void rejectsInvalidUpdateRequestBeforeCallingService() throws Exception {
        UUID kitchenId = UUID.randomUUID();

        mockMvc.perform(patch("/api/v1/kitchens/{id}", kitchenId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nameEn":" ","nameAr":" ","kitchenType":null}
                                """))
                .andExpect(status().isBadRequest());

        verify(kitchenService, never()).updateKitchen(any(), any(), any());
    }

    @Test
    void updateEndpointRequiresKitchenManageAuthority() throws Exception {
        PreAuthorize permission = KitchenController.class
                .getDeclaredMethod(
                        "updateKitchen", UUID.class, CurrentUser.class, UpdateKitchenRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('kitchen.manage')");
    }

    @Test
    void searchesKitchensUsingAllSupportedFilters() throws Exception {
        UUID kitchenId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        when(kitchenService.searchKitchens(any(KitchenSearchQuery.class), any(CurrentUser.class)))
                .thenReturn(List.of(new com.ikal.ops.kitchen.dto.KitchenSummary(
                        kitchenId,
                        currentUser.ikalCompanyId(),
                        outletId,
                        UUID.randomUUID(),
                        "Brand",
                        "Arabic Brand",
                        "Riyadh",
                        "Prep Kitchen",
                        "Arabic Kitchen Name",
                        "PREP_KITCHEN",
                        2,
                        "ACTIVE")));

        mockMvc.perform(get("/api/v1/kitchens")
                        .param("ikalCompanyId", currentUser.ikalCompanyId().toString())
                        .param("outletId", outletId.toString())
                        .param("kitchenType", "PREP_KITCHEN")
                        .param("status", "ACTIVE")
                        .param("query", "prep"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].id").value(kitchenId.toString()))
                .andExpect(jsonPath("$.data[0].outletId").value(outletId.toString()))
                .andExpect(jsonPath("$.data[0].kitchenType").value("PREP_KITCHEN"))
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"));

        ArgumentCaptor<KitchenSearchQuery> query = ArgumentCaptor.forClass(KitchenSearchQuery.class);
        verify(kitchenService).searchKitchens(
                query.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(query.getValue().ikalCompanyId()).isEqualTo(currentUser.ikalCompanyId());
        assertThat(query.getValue().outletId()).isEqualTo(outletId);
        assertThat(query.getValue().kitchenType()).isEqualTo(KitchenType.PREP_KITCHEN);
        assertThat(query.getValue().status()).isEqualTo(KitchenStatus.ACTIVE);
        assertThat(query.getValue().query()).isEqualTo("prep");
    }

    @Test
    void rejectsSearchWithoutRequiredCompanyBeforeCallingService() throws Exception {
        mockMvc.perform(get("/api/v1/kitchens"))
                .andExpect(status().isBadRequest());

        verify(kitchenService, never()).searchKitchens(any(), any());
    }

    @Test
    void searchEndpointRequiresKitchenReadAuthority() throws Exception {
        PreAuthorize permission = KitchenController.class
                .getDeclaredMethod(
                        "searchKitchens",
                        CurrentUser.class,
                        UUID.class,
                        UUID.class,
                        KitchenType.class,
                        KitchenStatus.class,
                        String.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('kitchen.read')");
    }

    @Test
    void getsKitchenByIdAndReturnsRepresentation() throws Exception {
        UUID kitchenId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        when(kitchenService.getKitchen(kitchenId, currentUser))
                .thenReturn(new KitchenResponse(
                        kitchenId,
                        currentUser.ikalCompanyId(),
                        outletId,
                        "Shared Kitchen",
                        "Arabic Kitchen Name",
                        KitchenType.SHARED_KITCHEN,
                        4,
                        KitchenStatus.ACTIVE,
                        0L));

        mockMvc.perform(get("/api/v1/kitchens/{id}", kitchenId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(kitchenId.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId")
                        .value(currentUser.ikalCompanyId().toString()))
                .andExpect(jsonPath("$.data.outletId").value(outletId.toString()))
                .andExpect(jsonPath("$.data.nameEn").value("Shared Kitchen"))
                .andExpect(jsonPath("$.data.kitchenType").value("SHARED_KITCHEN"))
                .andExpect(jsonPath("$.data.capacityLevel").value(4))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(kitchenService).getKitchen(
                org.mockito.ArgumentMatchers.eq(kitchenId),
                org.mockito.ArgumentMatchers.same(currentUser));
    }

    @Test
    void getByIdEndpointRequiresKitchenReadAuthority() throws Exception {
        PreAuthorize permission = KitchenController.class
                .getDeclaredMethod("getKitchen", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('kitchen.read')");
    }
}
