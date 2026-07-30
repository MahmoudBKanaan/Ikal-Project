package com.ikal.ops.brand.dto;

import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import java.util.UUID;

/**
 * Brand search criteria.
 *
 * <p><strong>Ensure one legal entity can own multiple brands.</strong> Optional {@code
 * legalEntityId} filters to all brands owned by that LE (0..N results).
 */
public record BrandSearchQuery(
        UUID ikalCompanyId,
        /** When set, returns every brand linked to this legal entity (multi-brand ownership). */
        UUID legalEntityId,
        BrandType brandType,
        BrandPositioning positioning,
        BrandStatus status,
        String query
) {
}
