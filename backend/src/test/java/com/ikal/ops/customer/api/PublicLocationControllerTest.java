package com.ikal.ops.customer.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.context.RequestContext;
import com.ikal.ops.common.context.RequestContextHolder;
import com.ikal.ops.customer.dto.LocationCityResponse;
import com.ikal.ops.customer.dto.LocationNeighborhoodResponse;
import com.ikal.ops.customer.service.LocationCatalogueService;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicLocationControllerTest {
    @Mock private LocationCatalogueService locations;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        RequestContextHolder.clear();
        mockMvc = MockMvcBuilders.standaloneSetup(new PublicLocationController(locations)).build();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.clear();
    }

    @Test
    void listsCitiesWithStableIdsAndEnglishNames() throws Exception {
        UUID abhaId = UUID.fromString("13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6");
        when(locations.searchCities(eq("Abha"), eq("en"), any(PaginationRequest.class)))
                .thenReturn(PageResponse.of(List.of(new LocationCityResponse(
                        abhaId, "15", "Abha", "ابها", "Abha")), 0, 20, 1));

        mockMvc.perform(get("/api/v1/public/locations/cities").param("query", "Abha"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content[0].id").value(abhaId.toString()))
                .andExpect(jsonPath("$.data.content[0].name").value("Abha"))
                .andExpect(jsonPath("$.data.content[0].nameAr").value("ابها"))
                .andExpect(jsonPath("$.data.content[0].nameEn").value("Abha"));
    }

    @Test
    void listsArabicCityNamesForArabicAcceptLanguageVariants() throws Exception {
        RequestContextHolder.set(RequestContext.anonymous(UUID.randomUUID(), "ar-SA"));
        UUID abhaId = UUID.fromString("13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6");
        when(locations.searchCities(eq("أبها"), eq("ar-sa"), any(PaginationRequest.class)))
                .thenReturn(PageResponse.of(List.of(new LocationCityResponse(
                        abhaId, "15", "ابها", "ابها", "Abha")), 0, 20, 1));

        mockMvc.perform(get("/api/v1/public/locations/cities").param("query", "أبها"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].name").value("ابها"))
                .andExpect(jsonPath("$.data.content[0].id").value(abhaId.toString()));
    }

    @Test
    void listsNeighborhoodsOnlyForTheRequestedCity() throws Exception {
        UUID cityId = UUID.fromString("13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6");
        UUID neighborhoodId = UUID.fromString("6cf7c329-32d0-56fe-83e0-ce9329806a3e");
        when(locations.searchNeighborhoods(
                        eq(cityId), isNull(), eq("en"), any(PaginationRequest.class)))
                .thenReturn(PageResponse.of(List.of(new LocationNeighborhoodResponse(
                        neighborhoodId, cityId, "10600015001", "Al Manhal Dist.",
                        "حي المنهل", "Al Manhal Dist.")), 0, 20, 1));

        mockMvc.perform(get("/api/v1/public/locations/cities/{cityId}/neighborhoods", cityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content[0].id").value(neighborhoodId.toString()))
                .andExpect(jsonPath("$.data.content[0].cityId").value(cityId.toString()))
                .andExpect(jsonPath("$.data.content[0].name").value("Al Manhal Dist."))
                .andExpect(jsonPath("$.data.content[0].nameAr").value("حي المنهل"));

        ArgumentCaptor<UUID> requestedCity = ArgumentCaptor.forClass(UUID.class);
        verify(locations).searchNeighborhoods(
                requestedCity.capture(), isNull(), eq("en"), any(PaginationRequest.class));
        assertThat(requestedCity.getValue()).isEqualTo(cityId);
    }

    @Test
    void returnsASingleCityByStableId() throws Exception {
        UUID cityId = UUID.fromString("13d1a4d2-cfe8-5490-99c6-ffd1142f4ba6");
        when(locations.getCity(cityId, "en"))
                .thenReturn(new LocationCityResponse(cityId, "15", "Abha", "ابها", "Abha"));

        mockMvc.perform(get("/api/v1/public/locations/cities/{cityId}", cityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(cityId.toString()))
                .andExpect(jsonPath("$.data.nameEn").value("Abha"))
                .andExpect(jsonPath("$.data.nameAr").value("ابها"));
    }

    @Test
    void rejectsMalformedCityIdsBeforeCallingTheCatalogue() throws Exception {
        mockMvc.perform(get("/api/v1/public/locations/cities/not-a-uuid/neighborhoods"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void publicLocationEndpointsDoNotRequireAuthentication() throws Exception {
        for (Method method : PublicLocationController.class.getDeclaredMethods()) {
            if (method.isSynthetic() || method.getName().equals("currentLocale")) {
                continue;
            }
            assertThat(method.getAnnotation(PreAuthorize.class)).isNull();
        }
    }
}
