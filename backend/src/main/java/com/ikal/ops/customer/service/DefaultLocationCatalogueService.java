package com.ikal.ops.customer.service;

import com.ikal.ops.common.api.PageResponse;
import com.ikal.ops.common.api.PaginationRequest;
import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import com.ikal.ops.customer.domain.LocationLocales;
import com.ikal.ops.customer.domain.LocationRecordStatus;
import com.ikal.ops.customer.domain.SaudiCity;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import com.ikal.ops.customer.dto.CanonicalLocation;
import com.ikal.ops.customer.dto.LocationCityResponse;
import com.ikal.ops.customer.dto.LocationNeighborhoodResponse;
import com.ikal.ops.customer.repository.SaudiCityRepository;
import com.ikal.ops.customer.repository.SaudiNeighborhoodRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultLocationCatalogueService implements LocationCatalogueService {
    static final int MAX_QUERY_CODE_POINTS = 80;

    private final SaudiCityRepository cityRepository;
    private final SaudiNeighborhoodRepository neighborhoodRepository;

    public DefaultLocationCatalogueService(
            SaudiCityRepository cityRepository,
            SaudiNeighborhoodRepository neighborhoodRepository) {
        this.cityRepository = Objects.requireNonNull(cityRepository, "cityRepository is required");
        this.neighborhoodRepository = Objects.requireNonNull(
                neighborhoodRepository, "neighborhoodRepository is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LocationCityResponse> searchCities(
            String query, String locale, PaginationRequest pagination) {
        PaginationRequest page = Objects.requireNonNull(pagination, "pagination is required");
        String normalized = normalizeQuery(query);
        boolean arabic = LocationLocales.isArabic(locale);
        PageRequest pageRequest = PageRequest.of(page.page(), page.size());
        return PageResponse.from(
                normalized == null
                        ? cityRepository.findActive(
                                LocationRecordStatus.ACTIVE, arabic, pageRequest)
                        : cityRepository.searchActive(
                                LocationRecordStatus.ACTIVE, normalized, arabic, pageRequest),
                city -> LocationCityResponse.from(city, locale));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<LocationNeighborhoodResponse> searchNeighborhoods(
            UUID cityId, String query, String locale, PaginationRequest pagination) {
        Objects.requireNonNull(cityId, "cityId is required");
        requireActiveCity(cityId);
        PaginationRequest page = Objects.requireNonNull(pagination, "pagination is required");
        String normalized = normalizeQuery(query);
        boolean arabic = LocationLocales.isArabic(locale);
        PageRequest pageRequest = PageRequest.of(page.page(), page.size());
        return PageResponse.from(
                normalized == null
                        ? neighborhoodRepository.findActiveByCity(
                                cityId, LocationRecordStatus.ACTIVE, arabic, pageRequest)
                        : neighborhoodRepository.searchActiveByCity(
                                cityId, LocationRecordStatus.ACTIVE, normalized, arabic, pageRequest),
                neighborhood -> LocationNeighborhoodResponse.from(neighborhood, locale));
    }

    @Override
    @Transactional(readOnly = true)
    public LocationCityResponse getCity(UUID cityId, String locale) {
        return LocationCityResponse.from(requireActiveCity(cityId), locale);
    }

    @Override
    @Transactional(readOnly = true)
    public CanonicalLocation requireActivePair(UUID cityId, UUID neighborhoodId) {
        SaudiCity city = requireActiveCity(cityId);
        SaudiNeighborhood neighborhood = requireActiveNeighborhood(neighborhoodId);
        if (!neighborhood.belongsToCity(city.getId())) {
            throw BusinessRuleException.forMessageKey("business.location.neighborhood_city_mismatch");
        }
        return new CanonicalLocation(city, neighborhood);
    }

    @Override
    @Transactional(readOnly = true)
    public SaudiCity requireActiveCity(UUID cityId) {
        Objects.requireNonNull(cityId, "cityId is required");
        SaudiCity city = cityRepository.findByIdAndDeletedAtIsNull(cityId)
                .orElseThrow(() -> BusinessRuleException.forMessageKey(
                        "business.location.city_unknown"));
        if (!city.isActive()) {
            throw BusinessRuleException.forMessageKey("business.location.inactive");
        }
        return city;
    }

    @Override
    @Transactional(readOnly = true)
    public SaudiNeighborhood requireActiveNeighborhood(UUID neighborhoodId) {
        Objects.requireNonNull(neighborhoodId, "neighborhoodId is required");
        SaudiNeighborhood neighborhood = neighborhoodRepository.findByIdAndDeletedAtIsNull(neighborhoodId)
                .orElseThrow(() -> BusinessRuleException.forMessageKey(
                        "business.location.neighborhood_unknown"));
        if (!neighborhood.isActive()) {
            throw BusinessRuleException.forMessageKey("business.location.inactive");
        }
        return neighborhood;
    }

    static String normalizeQuery(String query) {
        if (!StringUtils.hasText(query)) {
            return null;
        }
        if (query.codePoints().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("query is invalid");
        }
        if (query.codePointCount(0, query.length()) > MAX_QUERY_CODE_POINTS) {
            throw new IllegalArgumentException("query is too long");
        }
        String normalized = ArabicSearchNormalizer.normalizeForSearch(query);
        return StringUtils.hasText(normalized) ? normalized : null;
    }

}
