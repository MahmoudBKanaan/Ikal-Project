package com.ikal.ops.legalentity.api;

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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.legalentity.dto.CreateLegalEntityCommand;
import com.ikal.ops.legalentity.dto.CreateLegalEntityRequest;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import com.ikal.ops.legalentity.dto.LegalEntitySearchQuery;
import com.ikal.ops.legalentity.dto.LifecycleReasonRequest;
import com.ikal.ops.legalentity.dto.UpdateLegalEntityCommand;
import com.ikal.ops.legalentity.dto.UpdateLegalEntityRequest;
import com.ikal.ops.legalentity.service.LegalEntityService;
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
class LegalEntityControllerTest {

    @Mock
    private LegalEntityService legalEntityService;

    @Mock
    private CurrentUserResolver currentUserResolver;

    private CurrentUser currentUser;
    private MockMvc mockMvc;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        UUID companyId = UUID.randomUUID();
        currentUser = new CurrentUser(
                UUID.randomUUID(), companyId, "legal-entity-admin", Set.of("legal_entity.manage"), Set.of());
        org.mockito.Mockito.lenient().when(currentUserResolver.currentUser()).thenReturn(currentUser);
        mockMvc = MockMvcBuilders
                .standaloneSetup(new LegalEntityController(legalEntityService))
                .setCustomArgumentResolvers(new CurrentUserMethodArgumentResolver(currentUserResolver))
                .build();
        objectMapper = new ObjectMapper();
    }

    @Test
    void createsLegalEntityWithoutMandatoryBrandAndReturnsCreated() throws Exception {
        UUID legalEntityId = UUID.randomUUID();
        UUID companyId = currentUser.ikalCompanyId();
        when(legalEntityService.createLegalEntity(any(CreateLegalEntityCommand.class), any(CurrentUser.class)))
                .thenReturn(new LegalEntityResponse(
                        legalEntityId,
                        companyId,
                        null,
                        "Ikal Trading",
                        "Ikal Trading AR",
                        null,
                        null,
                        null,
                        "Riyadh",
                        "SA",
                        LegalEntityStatus.ACTIVE,
                        0L,
                        null,
                        null,
                        List.of(),
                        List.of()));

        mockMvc.perform(post("/api/v1/legal-entities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new java.util.LinkedHashMap<>(java.util.Map.of(
                                "ikalCompanyId", companyId,
                                "legalNameEn", " Ikal Trading ",
                                "legalNameAr", " Ikal Trading AR ",
                                "city", " Riyadh ",
                                "countryCode", "SA")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data.brandId").doesNotExist())
                .andExpect(jsonPath("$.data.countryCode").value("SA"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        ArgumentCaptor<CreateLegalEntityCommand> command = ArgumentCaptor.forClass(CreateLegalEntityCommand.class);
        verify(legalEntityService).createLegalEntity(command.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        org.assertj.core.api.Assertions.assertThat(command.getValue().brandId()).isNull();
        org.assertj.core.api.Assertions.assertThat(command.getValue().ikalCompanyId()).isEqualTo(companyId);
    }

    @Test
    void rejectsInvalidCreateRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/v1/legal-entities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ikalCompanyId":null,"legalNameEn":" ","legalNameAr":" ","countryCode":"SAU"}
                                """))
                .andExpect(status().isBadRequest());

        verify(legalEntityService, never()).createLegalEntity(any(), any());
    }

    @Test
    void activateAndDeactivateRequireManageAuthority() throws Exception {
        org.springframework.security.access.prepost.PreAuthorize activate =
                LegalEntityController.class
                        .getDeclaredMethod("activateLegalEntity", UUID.class, CurrentUser.class)
                        .getAnnotation(org.springframework.security.access.prepost.PreAuthorize.class);
        org.springframework.security.access.prepost.PreAuthorize deactivate =
                LegalEntityController.class
                        .getDeclaredMethod(
                                "deactivateLegalEntity",
                                UUID.class,
                                CurrentUser.class,
                                LifecycleReasonRequest.class)
                        .getAnnotation(org.springframework.security.access.prepost.PreAuthorize.class);
        assertThat(activate.value()).isEqualTo("hasAuthority('legal_entity.manage')");
        assertThat(deactivate.value()).isEqualTo("hasAuthority('legal_entity.manage')");
    }

    @Test
    void createEndpointRequiresLegalEntityManageAuthority() throws Exception {
        PreAuthorize permission = LegalEntityController.class
                .getDeclaredMethod("createLegalEntity", CurrentUser.class, CreateLegalEntityRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('legal_entity.manage')");
    }

    @Test
    void updatesLegalEntityAndReturnsUpdatedRepresentation() throws Exception {
        UUID legalEntityId = UUID.randomUUID();
        UUID companyId = currentUser.ikalCompanyId();
        when(legalEntityService.updateLegalEntity(
                        org.mockito.ArgumentMatchers.eq(legalEntityId),
                        any(UpdateLegalEntityCommand.class),
                        org.mockito.ArgumentMatchers.same(currentUser)))
                .thenReturn(new LegalEntityResponse(
                        legalEntityId,
                        companyId,
                        null,
                        "Ikal Trading Company",
                        "Ikal Trading Company AR",
                        null,
                        "VAT-200",
                        "Riyadh 456",
                        "Jeddah",
                        "SA",
                        LegalEntityStatus.SUSPENDED,
                        0L,
                        null,
                        null,
                        List.of(),
                        List.of()));

        mockMvc.perform(patch("/api/v1/legal-entities/{id}", legalEntityId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "legalNameEn":"Ikal Trading Company",
                                  "legalNameAr":"Ikal Trading Company AR",
                                  "vatRegistrationNumber":"VAT-200",
                                  "nationalAddress":"Riyadh 456",
                                  "city":"Jeddah",
                                  "countryCode":"SA",
                                  "status":"SUSPENDED",
                                  "statusReason":"CR renewal pending"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data.legalNameEn").value("Ikal Trading Company"))
                .andExpect(jsonPath("$.data.status").value("SUSPENDED"));

        ArgumentCaptor<UpdateLegalEntityCommand> command = ArgumentCaptor.forClass(UpdateLegalEntityCommand.class);
        verify(legalEntityService).updateLegalEntity(
                org.mockito.ArgumentMatchers.eq(legalEntityId),
                command.capture(),
                org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(command.getValue().status()).isEqualTo(LegalEntityStatus.SUSPENDED);
        assertThat(command.getValue().statusReason()).isEqualTo("CR renewal pending");
    }

    @Test
    void rejectsInvalidUpdateBeforeCallingService() throws Exception {
        mockMvc.perform(patch("/api/v1/legal-entities/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"legalNameEn":" ","legalNameAr":" ","countryCode":"SAU"}
                                """))
                .andExpect(status().isBadRequest());

        verify(legalEntityService, never()).updateLegalEntity(any(), any(), any());
    }

    @Test
    void updateEndpointRequiresLegalEntityManageAuthority() throws Exception {
        PreAuthorize permission = LegalEntityController.class
                .getDeclaredMethod(
                        "updateLegalEntity", UUID.class, CurrentUser.class, UpdateLegalEntityRequest.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('legal_entity.manage')");
    }

    @Test
    void searchesLegalEntitiesUsingCompanyBrandStatusAndTextFilters() throws Exception {
        UUID companyId = currentUser.ikalCompanyId();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        when(legalEntityService.searchLegalEntities(any(LegalEntitySearchQuery.class),
                        org.mockito.ArgumentMatchers.same(currentUser)))
                .thenReturn(List.of(new LegalEntityResponse(
                        legalEntityId,
                        companyId,
                        brandId,
                        "Ikal Trading",
                        "Ikal Trading AR",
                        "CR-100",
                        "VAT-100",
                        "Riyadh 123",
                        "Riyadh",
                        "SA",
                        LegalEntityStatus.ACTIVE,
                        0L,
                        null,
                        null,
                        List.of(),
                        List.of())));

        mockMvc.perform(get("/api/v1/legal-entities")
                        .param("ikalCompanyId", companyId.toString())
                        .param("brandId", brandId.toString())
                        .param("status", "ACTIVE")
                        .param("query", "  Ikal  "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].id").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data[0].brandId").doesNotExist())
                .andExpect(jsonPath("$.data[0].status").value("ACTIVE"));

        ArgumentCaptor<LegalEntitySearchQuery> query = ArgumentCaptor.forClass(LegalEntitySearchQuery.class);
        verify(legalEntityService).searchLegalEntities(
                query.capture(), org.mockito.ArgumentMatchers.same(currentUser));
        assertThat(query.getValue().ikalCompanyId()).isEqualTo(companyId);
        assertThat(query.getValue().brandId()).isEqualTo(brandId);
        assertThat(query.getValue().status()).isEqualTo(LegalEntityStatus.ACTIVE);
        assertThat(query.getValue().query()).isEqualTo("Ikal");
    }

    @Test
    void rejectsSearchWithoutRequiredCompanyId() throws Exception {
        mockMvc.perform(get("/api/v1/legal-entities")).andExpect(status().isBadRequest());

        verify(legalEntityService, never()).searchLegalEntities(any(), any());
    }

    @Test
    void searchEndpointRequiresLegalEntityReadAuthority() throws Exception {
        PreAuthorize permission = LegalEntityController.class
                .getDeclaredMethod(
                        "searchLegalEntities",
                        CurrentUser.class,
                        UUID.class,
                        UUID.class,
                        LegalEntityStatus.class,
                        String.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('legal_entity.read')");
    }

    @Test
    void getsLegalEntityByIdUsingAuthenticatedUser() throws Exception {
        UUID companyId = currentUser.ikalCompanyId();
        UUID legalEntityId = UUID.randomUUID();
        when(legalEntityService.getLegalEntity(legalEntityId, currentUser))
                .thenReturn(new LegalEntityResponse(
                        legalEntityId,
                        companyId,
                        null,
                        "Ikal Trading",
                        "Ikal Trading AR",
                        "CR-100",
                        "VAT-100",
                        "Riyadh 123",
                        "Riyadh",
                        "SA",
                        LegalEntityStatus.ACTIVE,
                        0L,
                        null,
                        null,
                        List.of(),
                        List.of()));

        mockMvc.perform(get("/api/v1/legal-entities/{id}", legalEntityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(legalEntityId.toString()))
                .andExpect(jsonPath("$.data.ikalCompanyId").value(companyId.toString()))
                .andExpect(jsonPath("$.data.legalNameEn").value("Ikal Trading"))
                .andExpect(jsonPath("$.data.status").value("ACTIVE"));

        verify(legalEntityService).getLegalEntity(legalEntityId, currentUser);
    }

    @Test
    void rejectsMalformedLegalEntityIdBeforeCallingService() throws Exception {
        mockMvc.perform(get("/api/v1/legal-entities/not-a-uuid"))
                .andExpect(status().isBadRequest());

        verify(legalEntityService, never()).getLegalEntity(any(), any());
    }

    @Test
    void getByIdEndpointRequiresLegalEntityReadAuthority() throws Exception {
        PreAuthorize permission = LegalEntityController.class
                .getDeclaredMethod("getLegalEntity", UUID.class, CurrentUser.class)
                .getAnnotation(PreAuthorize.class);

        assertThat(permission).isNotNull();
        assertThat(permission.value()).isEqualTo("hasAuthority('legal_entity.read')");
    }
}
