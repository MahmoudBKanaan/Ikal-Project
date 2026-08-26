package com.ikal.ops.customer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.customer.domain.LocationRecordStatus;
import com.ikal.ops.customer.domain.SaudiCity;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import com.ikal.ops.customer.repository.SaudiCityRepository;
import com.ikal.ops.customer.repository.SaudiNeighborhoodRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class DefaultLocationCatalogueServiceTest {
    @Mock private SaudiCityRepository cityRepository;
    @Mock private SaudiNeighborhoodRepository neighborhoodRepository;

    private DefaultLocationCatalogueService service;
    private UUID riyadhId;
    private UUID abhaId;
    private UUID olayaId;
    private SaudiCity riyadh;
    private SaudiCity abha;
    private SaudiNeighborhood olaya;

    @BeforeEach
    void setUp() throws Exception {
        service = new DefaultLocationCatalogueService(cityRepository, neighborhoodRepository);
        riyadhId = UUID.randomUUID();
        abhaId = UUID.randomUUID();
        olayaId = UUID.randomUUID();
        riyadh = city(riyadhId, "3", "الرياض", "Riyadh");
        abha = city(abhaId, "15", "ابها", "Abha");
        olaya = neighborhood(olayaId, riyadhId, "10100003075", "حي العليا", "Al Olaya Dist.");
    }

    @Test
    void searchesArabicCityTextAgainstNormalizedCatalogue() {
        when(cityRepository.searchActive(
                eq(LocationRecordStatus.ACTIVE),
                eq(ArabicSearchNormalizer.normalizeForSearch("الرياض")),
                eq(true),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(riyadh)));

        assertThat(service.searchCities("الرياض", "ar", PaginationRequest.defaults())
                .content())
                .singleElement()
                .satisfies(city -> {
                    assertThat(city.id()).isEqualTo(riyadhId);
                    assertThat(city.name()).isEqualTo("الرياض");
                    assertThat(city.nameEn()).isEqualTo("Riyadh");
                });
    }

    @Test
    void searchesEnglishCityTextAndReturnsEnglishDisplayName() {
        when(cityRepository.searchActive(
                eq(LocationRecordStatus.ACTIVE),
                eq("abha"),
                eq(false),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(abha)));

        assertThat(service.searchCities("Abha", "en", PaginationRequest.defaults())
                .content().getFirst().name())
                .isEqualTo("Abha");
    }

    @Test
    void loadsUnfilteredCitiesWithoutBindingNullIntoLike() {
        when(cityRepository.findActive(
                eq(LocationRecordStatus.ACTIVE), eq(false), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(abha)));

        assertThat(service.searchCities(null, "en", PaginationRequest.defaults())
                .content().getFirst().id())
                .isEqualTo(abhaId);
        verify(cityRepository).findActive(
                eq(LocationRecordStatus.ACTIVE), eq(false), any(Pageable.class));
    }

    @Test
    void preservesRequestedCityPageAndResponseMetadata() {
        var requested = PaginationRequest.of(2, 5);
        var pageable = org.springframework.data.domain.PageRequest.of(2, 5);
        when(cityRepository.findActive(
                eq(LocationRecordStatus.ACTIVE), eq(false), eq(pageable)))
                .thenReturn(new PageImpl<>(List.of(abha), pageable, 17));

        var response = service.searchCities(null, "en", requested);

        assertThat(response.page()).isEqualTo(2);
        assertThat(response.size()).isEqualTo(5);
        assertThat(response.totalElements()).isEqualTo(17);
        assertThat(response.totalPages()).isEqualTo(4);
        assertThat(response.hasPrevious()).isTrue();
        assertThat(response.hasNext()).isTrue();
    }

    @Test
    void localizesCityNamesForArabicLanguageTags() {
        when(cityRepository.searchActive(
                eq(LocationRecordStatus.ACTIVE),
                eq(ArabicSearchNormalizer.normalizeForSearch("ابها")),
                eq(true),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(abha)));

        assertThat(service.searchCities("ابها", "ar-SA", PaginationRequest.defaults())
                .content().getFirst().name())
                .isEqualTo("ابها");
        assertThat(abha.localizedName("ar-SA")).isEqualTo("ابها");
        assertThat(abha.localizedName("en")).isEqualTo("Abha");
    }

    @Test
    void searchesNeighborhoodsOnlyInsideTheSelectedCity() {
        when(cityRepository.findByIdAndDeletedAtIsNull(riyadhId)).thenReturn(Optional.of(riyadh));
        when(neighborhoodRepository.searchActiveByCity(
                eq(riyadhId),
                eq(LocationRecordStatus.ACTIVE),
                eq(ArabicSearchNormalizer.normalizeForSearch("العليا")),
                eq(true),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(olaya)));

        assertThat(service.searchNeighborhoods(
                        riyadhId, "العليا", "ar", PaginationRequest.defaults())
                .content())
                .singleElement()
                .satisfies(neighborhood -> {
                    assertThat(neighborhood.cityId()).isEqualTo(riyadhId);
                    assertThat(neighborhood.name()).isEqualTo("حي العليا");
                });

        ArgumentCaptor<UUID> cityId = ArgumentCaptor.forClass(UUID.class);
        verify(neighborhoodRepository).searchActiveByCity(
                cityId.capture(),
                eq(LocationRecordStatus.ACTIVE),
                eq(ArabicSearchNormalizer.normalizeForSearch("العليا")),
                eq(true),
                any(Pageable.class));
        assertThat(cityId.getValue()).isEqualTo(riyadhId);
    }

    @Test
    void searchesEnglishNeighborhoodsInsideSelectedCity() {
        when(cityRepository.findByIdAndDeletedAtIsNull(riyadhId)).thenReturn(Optional.of(riyadh));
        when(neighborhoodRepository.searchActiveByCity(
                eq(riyadhId),
                eq(LocationRecordStatus.ACTIVE),
                eq("olaya"),
                eq(false),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(olaya)));

        assertThat(service.searchNeighborhoods(
                        riyadhId, "Olaya", "en", PaginationRequest.defaults())
                .content().getFirst().name())
                .isEqualTo("Al Olaya Dist.");
    }

    @Test
    void loadsUnfilteredNeighborhoodsWithoutBindingNullIntoLike() {
        when(cityRepository.findByIdAndDeletedAtIsNull(riyadhId)).thenReturn(Optional.of(riyadh));
        when(neighborhoodRepository.findActiveByCity(
                eq(riyadhId),
                eq(LocationRecordStatus.ACTIVE),
                eq(false),
                any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(olaya)));

        assertThat(service.searchNeighborhoods(
                        riyadhId, "  ", "en", PaginationRequest.defaults())
                .content().getFirst().id())
                .isEqualTo(olayaId);
        verify(neighborhoodRepository).findActiveByCity(
                eq(riyadhId),
                eq(LocationRecordStatus.ACTIVE),
                eq(false),
                any(Pageable.class));
    }

    @Test
    void rejectsUnknownCityAndNeighborhoodAndCrossCityPair() throws Exception {
        when(cityRepository.findByIdAndDeletedAtIsNull(riyadhId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.requireActiveCity(riyadhId))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(error -> ((BusinessRuleException) error).resolvedMessageKey())
                .isEqualTo("business.location.city_unknown");

        when(neighborhoodRepository.findByIdAndDeletedAtIsNull(olayaId))
                .thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.requireActiveNeighborhood(olayaId))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(error -> ((BusinessRuleException) error).resolvedMessageKey())
                .isEqualTo("business.location.neighborhood_unknown");

        SaudiNeighborhood foreign = neighborhood(
                UUID.randomUUID(), abhaId, "10600015001", "حي المنهل", "Al Manhal Dist.");
        when(cityRepository.findByIdAndDeletedAtIsNull(riyadhId)).thenReturn(Optional.of(riyadh));
        when(neighborhoodRepository.findByIdAndDeletedAtIsNull(foreign.getId()))
                .thenReturn(Optional.of(foreign));
        assertThatThrownBy(() -> service.requireActivePair(riyadhId, foreign.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(error -> ((BusinessRuleException) error).resolvedMessageKey())
                .isEqualTo("business.location.neighborhood_city_mismatch");
    }

    @Test
    void rejectsInactiveCatalogueRecords() {
        riyadh.deactivate();
        when(cityRepository.findByIdAndDeletedAtIsNull(riyadhId)).thenReturn(Optional.of(riyadh));
        assertThatThrownBy(() -> service.requireActiveCity(riyadhId))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(error -> ((BusinessRuleException) error).resolvedMessageKey())
                .isEqualTo("business.location.inactive");

        olaya.deactivate();
        when(neighborhoodRepository.findByIdAndDeletedAtIsNull(olayaId))
                .thenReturn(Optional.of(olaya));
        assertThatThrownBy(() -> service.requireActiveNeighborhood(olayaId))
                .isInstanceOf(BusinessRuleException.class)
                .extracting(error -> ((BusinessRuleException) error).resolvedMessageKey())
                .isEqualTo("business.location.inactive");
    }

    @Test
    void rejectsOversizedOrControlQuery() {
        assertThatThrownBy(() -> service.searchCities("x".repeat(81), "en", PaginationRequest.defaults()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.searchCities("ab\u0001ha", "en", PaginationRequest.defaults()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static SaudiCity city(UUID id, String official, String ar, String en)
            throws Exception {
        SaudiCity city = new SaudiCity(official, ar, en, "1");
        setId(city, id);
        return city;
    }

    private static SaudiNeighborhood neighborhood(
            UUID id, UUID cityId, String official, String ar, String en) throws Exception {
        SaudiNeighborhood neighborhood = new SaudiNeighborhood(cityId, official, ar, en);
        setId(neighborhood, id);
        return neighborhood;
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
