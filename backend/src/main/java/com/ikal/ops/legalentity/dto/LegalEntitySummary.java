package com.ikal.ops.legalentity.dto;

import com.ikal.ops.common.dto.RelatedOrganizationRef;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import java.util.List;
import java.util.UUID;

/** Selector-safe legal-entity projection with authoritative dependent relationships. */
public record LegalEntitySummary(
        UUID id,
        UUID ikalCompanyId,
        String legalNameEn,
        String legalNameAr,
        String city,
        LegalEntityStatus status,
        List<RelatedOrganizationRef> relatedBrands,
        List<RelatedOrganizationRef> relatedOutlets) {

    public LegalEntitySummary {
        relatedBrands = List.copyOf(relatedBrands);
        relatedOutlets = List.copyOf(relatedOutlets);
    }

    public static LegalEntitySummary from(LegalEntityResponse response) {
        return new LegalEntitySummary(response.id(), response.ikalCompanyId(),
                response.legalNameEn(), response.legalNameAr(), response.city(), response.status(),
                response.relatedBrands(), response.relatedOutlets());
    }
}
