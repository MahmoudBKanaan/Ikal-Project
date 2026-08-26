package com.ikal.ops.customer.dto;

import com.ikal.ops.customer.domain.SaudiCity;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import java.util.Objects;
import java.util.UUID;

public record CanonicalLocation(SaudiCity city, SaudiNeighborhood neighborhood) {
    public CanonicalLocation {
        Objects.requireNonNull(city, "city is required");
        Objects.requireNonNull(neighborhood, "neighborhood is required");
    }

    public UUID cityId() {
        return city.getId();
    }

    public UUID neighborhoodId() {
        return neighborhood.getId();
    }
}
