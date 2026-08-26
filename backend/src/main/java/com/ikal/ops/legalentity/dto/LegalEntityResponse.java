package com.ikal.ops.legalentity.dto;

import com.ikal.ops.common.dto.RelatedOrganizationRef;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Legal entity API response (SKB §18.2).
 *
 * <p><strong>Ensure {@code legal_entities} has no mandatory brand relationship.</strong> {@code
 * brandId} may be null.
 */
public record LegalEntityResponse(
        UUID id,
        UUID ikalCompanyId,
        /** Optional legacy reverse-link; null when LE has no brand relationship. */
        UUID brandId,
        String legalNameEn,
        String legalNameAr,
        String commercialRegistrationNumber,
        String vatRegistrationNumber,
        String nationalAddress,
        String city,
        UUID cityId,
        UUID neighborhoodId,
        String countryCode,
        LegalEntityStatus status,
        Long version,
        Instant createdAt,
        Instant updatedAt,
        List<RelatedOrganizationRef> relatedBrands,
        List<RelatedOrganizationRef> relatedOutlets
) {
    public LegalEntityResponse(
            UUID id, UUID ikalCompanyId, UUID brandId, String legalNameEn,
            String legalNameAr, String commercialRegistrationNumber,
            String vatRegistrationNumber, String nationalAddress, String city,
            String countryCode, LegalEntityStatus status, Long version,
            Instant createdAt, Instant updatedAt,
            List<RelatedOrganizationRef> relatedBrands,
            List<RelatedOrganizationRef> relatedOutlets) {
        this(id, ikalCompanyId, brandId, legalNameEn, legalNameAr,
                commercialRegistrationNumber, vatRegistrationNumber, nationalAddress,
                city, null, null, countryCode, status, version, createdAt, updatedAt,
                relatedBrands, relatedOutlets);
    }

    public static LegalEntityResponse from(LegalEntity legalEntity) {
        return from(legalEntity, List.of(), List.of());
    }

    public static LegalEntityResponse from(
            LegalEntity legalEntity,
            List<RelatedOrganizationRef> relatedBrands,
            List<RelatedOrganizationRef> relatedOutlets) {
        return new LegalEntityResponse(
                legalEntity.getId(),
                legalEntity.getIkalCompanyId(),
                legalEntity.getBrandId(),
                legalEntity.getLegalNameEn(),
                legalEntity.getLegalNameAr(),
                legalEntity.getCommercialRegistrationNumber(),
                legalEntity.getVatRegistrationNumber(),
                legalEntity.getNationalAddress(),
                legalEntity.getCity(),
                legalEntity.getCityId(),
                legalEntity.getNeighborhoodId(),
                legalEntity.getCountryCode(),
                legalEntity.getStatus(),
                legalEntity.getVersion(),
                legalEntity.getCreatedAt(),
                legalEntity.getUpdatedAt(),
                relatedBrands,
                relatedOutlets);
    }
}
