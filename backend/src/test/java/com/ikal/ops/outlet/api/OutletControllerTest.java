package com.ikal.ops.outlet.api;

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

import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import com.ikal.ops.outlet.dto.CreateOutletCommand;
import com.ikal.ops.outlet.dto.CreateOutletRequest;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSearchQuery;
import com.ikal.ops.outlet.dto.UpdateOutletCommand;
import com.ikal.ops.outlet.dto.UpdateOutletRequest;
import com.ikal.ops.outlet.service.OutletService;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.CurrentUserMethodArgumentResolver;
import com.ikal.ops.security.CurrentUserResolver;
import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@ExtendWith(MockitoExtension.class)
class OutletControllerTest {

    @Mock
    private OutletService outletService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        currentUser = new CurrentUser(
                UUID.randomUUID(), UUID.randomUUID(), "outlet-reader", Set.of("outlet.read"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new OutletController(outletService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
    }

    @Test
    void getsOutletByIdUsingAuthenticatedUser() throws Exception {
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(outletService.getOutlet(outletId, currentUser))
                .thenReturn(new OutletResponse(
                        outletId,
                        currentUser.ikalCompanyId(),
                        null,
                        brandId,
                        "Riyadh Branch",
                        "فرع الرياض",
                        OutletType.PHYSICAL_BRANCH,
                        "Riyadh",
                        "King Fahd Road",
                        "طريق الملك فهد",
                        new BigDecimal("24.7136"),
                        new BigDecimal("46.6753"),
                        OutletStatus.ACTIVE,
                        false,
                        0L));

        mockMvc.perform(get("/api/v1/outlets/{id}", outletId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(outletId.toString()))
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.legalEntityId").doesNotExist())
                .andExpect(jsonPath("$.data.outletType").value("PHYSICAL_BRANCH"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(outletService).getOutlet(outletId, currentUser);
    }

    @Test
    void rejectsMalformedOutletIdBeforeCallingService() throws Exception {
        mockMvc.perform(get("/api/v1/outlets/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(outletService, never()).getOutlet(any(), any());
    }

    @Test
    void getByIdRequiresOutletReadAuthority() throws Exception {
        PreAuthorize permission = OutletController.class
                .getDeclaredMethod("getOutlet", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('outlet.read')");
    }

    @Test
    void createsOutletWithoutMandatoryLegalEntityAndReturnsCreated() throws Exception {
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        when(outletService.createOutlet(any(CreateOutletCommand.class), any(CurrentUser.class)))
                .thenReturn(new OutletResponse(
                        outletId,
                        currentUser.ikalCompanyId(),
                        null,
                        brandId,
                        "Riyadh Branch",
                        "فرع الرياض",
                        OutletType.PHYSICAL_BRANCH,
                        "Riyadh",
                        "King Fahd Road",
                        "طريق الملك فهد",
                        new BigDecimal("24.7136"),
                        new BigDecimal("46.6753"),
                        OutletStatus.ACTIVE,
                        false,
                        0L));

        mockMvc.perform(post("/api/v1/outlets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ikalCompanyId":"%s",
                                  "brandId":"%s",
                                  "nameEn":"Riyadh Branch",
                                  "nameAr":"فرع الرياض",
                                  "outletType":"PHYSICAL_BRANCH",
                                  "city":"Riyadh",
                                  "addressEn":"King Fahd Road",
                                  "addressAr":"طريق الملك فهد",
                                  "latitude":24.7136,
                                  "longitude":46.6753
                                }
                                """.formatted(currentUser.ikalCompanyId(), brandId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(outletId.toString()))
                .andExpect(jsonPath("$.data.brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data.legalEntityId").doesNotExist())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        org.mockito.ArgumentCaptor<CreateOutletCommand> command =
                org.mockito.ArgumentCaptor.forClass(CreateOutletCommand.class);
        verify(outletService).createOutlet(command.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().brandId()).isEqualTo(brandId);
        assertThat(command.getValue().legalEntityId()).isNull();
    }

    @Test
    void rejectsInvalidCreateRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/outlets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ikalCompanyId":null,"brandId":null,"nameEn":" ","nameAr":" "}
                                """))
                .andExpect(status().isBadRequest());

        verify(outletService, never()).createOutlet(any(), any());
    }

    @Test
    void createEndpointRequiresOutletManageAuthority() throws Exception {
        PreAuthorize permission = OutletController.class
                .getDeclaredMethod("createOutlet", CurrentUser.class, CreateOutletRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('outlet.manage')");
    }

    @Test
    void updatesOutletLocationLifecycleAndLegalEntityLink() throws Exception {
        UUID outletId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        when(outletService.updateOutlet(
                        org.mockito.ArgumentMatchers.eq(outletId),
                        any(UpdateOutletCommand.class),
                        org.mockito.ArgumentMatchers.same(currentUser)))
                .thenReturn(new OutletResponse(
                        outletId,
                        currentUser.ikalCompanyId(),
                        legalEntityId,
                        brandId,
                        "Drive Through",
                        "درايف ثرو",
                        OutletType.DRIVE_THROUGH,
                        "Riyadh",
                        "Northern Ring Road",
                        "الطريق الدائري الشمالي",
                        new BigDecimal("24.800000"),
                        new BigDecimal("46.700000"),
                        OutletStatus.INACTIVE,
                        false,
                        0L));

        mockMvc.perform(patch("/api/v1/outlets/{id}", outletId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nameEn":"Drive Through",
                                  "nameAr":"درايف ثرو",
                                  "outletType":"DRIVE_THROUGH",
                                  "legalEntityId":"%s",
                                  "clearLegalEntity":false,
                                  "city":"Riyadh",
                                  "addressEn":"Northern Ring Road",
                                  "addressAr":"الطريق الدائري الشمالي",
                                  "latitude":24.800000,
                                  "longitude":46.700000,
                                  "status":"INACTIVE",
                                  "statusReason":"renovation"
                                }
                                """.formatted(legalEntityId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(outletId.toString()))
                .andExpect(jsonPath("$.data.legalEntityId").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data.outletType").value("DRIVE_THROUGH"))
                .andExpect(jsonPath("$.data.status").value("INACTIVE"));

        org.mockito.ArgumentCaptor<UpdateOutletCommand> command =
                org.mockito.ArgumentCaptor.forClass(UpdateOutletCommand.class);
        verify(outletService).updateOutlet(
                org.mockito.ArgumentMatchers.eq(outletId),
                command.capture(),
                org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().legalEntityId()).isEqualTo(legalEntityId);
        assertThat(command.getValue().status()).isEqualTo(OutletStatus.INACTIVE);
        assertThat(command.getValue().statusReason()).isEqualTo("renovation");
    }

    @Test
    void rejectsInvalidUpdateBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/outlets/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nameEn":" ","nameAr":" ","outletType":null}
                                """))
                .andExpect(status().isBadRequest());

        verify(outletService, never()).updateOutlet(any(), any(), any());
    }

    @Test
    void rejectsMalformedOutletIdOnUpdateBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/outlets/not-a-uuid")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nameEn":"Branch","nameAr":"فرع","outletType":"PHYSICAL_BRANCH"}
                                """))
                .andExpect(status().isBadRequest());

        verify(outletService, never()).updateOutlet(any(), any(), any());
    }

    @Test
    void updateEndpointRequiresOutletManageAuthority() throws Exception {
        PreAuthorize permission = OutletController.class
                .getDeclaredMethod("updateOutlet", UUID.class, CurrentUser.class, UpdateOutletRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('outlet.manage')");
    }

    @Test
    void searchesOutletsUsingCompanyBrandTypeStatusAndTextFilters() throws Exception {
        UUID companyId = currentUser.ikalCompanyId();
        UUID legalEntityId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID outletId = UUID.randomUUID();
        when(outletService.searchOutlets(any(OutletSearchQuery.class),
                        org.mockito.ArgumentMatchers.same(currentUser)))
                .thenReturn(List.of(new com.ikal.ops.outlet.dto.OutletSummary(
                        outletId,
                        companyId,
                        legalEntityId,
                        "Ikal Foods LLC",
                        "شركة إكال للأغذية",
                        brandId,
                        "Brand",
                        "علامة",
                        "Riyadh Drive Through",
                        "درايف ثرو الرياض",
                        "DRIVE_THROUGH",
                        "Riyadh",
                        "ACTIVE",
                        List.of())));

        mockMvc.perform(get("/api/v1/outlets")
                        .param("ikalCompanyId", companyId.toString())
                        .param("brandId", brandId.toString())
                        .param("outletType", "DRIVE_THROUGH")
                        .param("status", "ACTIVE")
                        .param("query", "  Riyadh  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(outletId.toString()))
                .andExpect(jsonPath("$.data[0].brandId").value(brandId.toString()))
                .andExpect(jsonPath("$.data[0].outletType").value("DRIVE_THROUGH"));

        org.mockito.ArgumentCaptor<OutletSearchQuery> query =
                org.mockito.ArgumentCaptor.forClass(OutletSearchQuery.class);
        verify(outletService).searchOutlets(query.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(query.getValue().ikalCompanyId()).isEqualTo(companyId);
        assertThat(query.getValue().brandId()).isEqualTo(brandId);
        assertThat(query.getValue().outletType()).isEqualTo(OutletType.DRIVE_THROUGH);
        assertThat(query.getValue().status()).isEqualTo(OutletStatus.ACTIVE);
        assertThat(query.getValue().query()).isEqualTo("Riyadh");
    }

    @Test
    void rejectsSearchWithoutRequiredCompanyId() throws Exception {
        mockMvc.perform(get("/api/v1/outlets")).andExpect(status().isBadRequest());

        verify(outletService, never()).searchOutlets(any(), any());
    }

    @Test
    void searchEndpointRequiresOutletReadAuthority() throws Exception {
        PreAuthorize permission = OutletController.class
                .getDeclaredMethod(
                        "searchOutlets",
                        CurrentUser.class,
                        UUID.class,
                        UUID.class,
                        UUID.class,
                        OutletType.class,
                        OutletStatus.class,
                        String.class,
                        String.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('outlet.read')");
    }
}
