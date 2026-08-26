package com.ikal.ops.order.service;

import com.ikal.ops.common.exception.BusinessRuleException;
import com.ikal.ops.customer.domain.CustomerAddress;
import com.ikal.ops.customer.dto.CanonicalLocation;
import com.ikal.ops.customer.repository.CustomerAddressRepository;
import com.ikal.ops.customer.service.LocationCatalogueService;
import com.ikal.ops.order.dto.DeliveryServiceabilityAssessment;
import com.ikal.ops.order.dto.OrderDeliveryAddressSnapshot;
import com.ikal.ops.outlet.domain.OutletServiceArea;
import com.ikal.ops.outlet.repository.OutletServiceAreaRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeliveryServiceabilityService {
    private final OutletServiceAreaRepository serviceAreas;
    private final CustomerAddressRepository addresses;
    private final LocationCatalogueService locations;

    public DeliveryServiceabilityService(
            OutletServiceAreaRepository serviceAreas,
            CustomerAddressRepository addresses,
            LocationCatalogueService locations) {
        this.serviceAreas = Objects.requireNonNull(serviceAreas, "serviceAreas is required");
        this.addresses = Objects.requireNonNull(addresses, "addresses is required");
        this.locations = Objects.requireNonNull(locations, "locations is required");
    }

    @Transactional(readOnly = true)
    public OrderDeliveryAddressSnapshot requireDeliverable(
            UUID customerId, UUID outletId, UUID addressId) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(outletId, "outletId is required");
        Objects.requireNonNull(addressId, "addressId is required");
        CustomerAddress address = addresses.findByIdAndDeletedAtIsNull(addressId)
                .filter(candidate -> candidate.belongsToCustomer(customerId))
                .orElseThrow(() -> BusinessRuleException.forMessageKey(
                        "business.delivery.not_available"));
        if (!address.isResolvedForDelivery()) {
            throw BusinessRuleException.forMessageKey("business.address.unresolved");
        }
        List<OutletServiceArea> areas = serviceAreas.findAccessibleByOutletId(outletId);
        if (!DeliveryServiceabilityEvaluator.isDeliverable(address, areas)) {
            throw BusinessRuleException.forMessageKey("business.delivery.not_available");
        }
        CanonicalLocation location = locations.requireActivePair(
                address.getCityId(), address.getNeighborhoodId());
        return OrderDeliveryAddressSnapshot.from(
                address,
                location.city().getNameEn(),
                location.neighborhood().getNameEn(),
                location.city().getNameAr(),
                location.neighborhood().getNameAr());
    }

    @Transactional(readOnly = true)
    public DeliveryServiceabilityAssessment assess(
            UUID customerId, UUID outletId, UUID addressId) {
        Objects.requireNonNull(customerId, "customerId is required");
        Objects.requireNonNull(outletId, "outletId is required");
        Objects.requireNonNull(addressId, "addressId is required");
        CustomerAddress address = addresses.findByIdAndDeletedAtIsNull(addressId)
                .filter(candidate -> candidate.belongsToCustomer(customerId))
                .orElseThrow(() -> BusinessRuleException.forMessageKey(
                        "business.delivery.not_available"));
        if (!address.isResolvedForDelivery()) {
            return DeliveryServiceabilityAssessment.unmatched(
                    address, "ADDRESS_UNRESOLVED", false);
        }
        boolean canonicalPairActive;
        try {
            locations.requireActivePair(address.getCityId(), address.getNeighborhoodId());
            canonicalPairActive = true;
        } catch (BusinessRuleException exception) {
            canonicalPairActive = false;
        }
        if (!canonicalPairActive) {
            return DeliveryServiceabilityAssessment.unmatched(
                    address, "CANONICAL_LOCATION_INACTIVE", false);
        }
        if (!DeliveryServiceabilityEvaluator.hasCoordinates(
                address.getLatitude(), address.getLongitude())) {
            return DeliveryServiceabilityAssessment.unmatched(
                    address, "COORDINATES_MISSING", true);
        }
        List<OutletServiceArea> areas = serviceAreas.findAccessibleByOutletId(outletId);
        if (areas.isEmpty()) {
            return DeliveryServiceabilityAssessment.unmatched(
                    address, "NO_SERVICE_AREAS", true);
        }
        return DeliveryServiceabilityEvaluator.bestMatch(address, areas)
                .map(area -> DeliveryServiceabilityAssessment.matched(address, area))
                .orElseGet(() -> DeliveryServiceabilityAssessment.unmatched(
                        address, "OUTSIDE_SERVICE_AREA", true));
    }
}
