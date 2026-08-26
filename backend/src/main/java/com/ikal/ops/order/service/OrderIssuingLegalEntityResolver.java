package com.ikal.ops.order.service;

import com.ikal.ops.accounting.domain.InvoiceProblemCode;
import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.repository.OutletRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Derives the issuing legal entity from brand/outlet records. Clients never choose it.
 */
@Service
public class OrderIssuingLegalEntityResolver {
    private final BrandRepository brands;
    private final OutletRepository outlets;
    private final LegalEntityRepository legalEntities;

    public OrderIssuingLegalEntityResolver(
            BrandRepository brands, OutletRepository outlets, LegalEntityRepository legalEntities) {
        this.brands = Objects.requireNonNull(brands, "brands is required");
        this.outlets = Objects.requireNonNull(outlets, "outlets is required");
        this.legalEntities = Objects.requireNonNull(legalEntities, "legalEntities is required");
    }

    public UUID resolve(UUID companyId, UUID brandId, UUID outletId) {
        Objects.requireNonNull(companyId, "companyId is required");
        Objects.requireNonNull(brandId, "brandId is required");
        Brand brand = brands.findAccessibleById(brandId)
                .filter(candidate -> candidate.belongsToIkalCompany(companyId))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (brand.getStatus() != BrandStatus.ACTIVE) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
        UUID brandLegalEntityId = brand.getLegalEntityId();
        if (brandLegalEntityId == null) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_MISSING);
        }
        LegalEntity legalEntity = legalEntities.findAccessibleById(brandLegalEntityId)
                .filter(candidate -> candidate.belongsToIkalCompany(companyId))
                .orElseThrow(() -> new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_MISSING));
        if (legalEntity.getStatus() != LegalEntityStatus.ACTIVE) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_NOT_ACTIVE);
        }
        if (outletId != null) {
            Outlet outlet = outlets.findAccessibleById(outletId)
                    .filter(candidate -> candidate.belongsToIkalCompany(companyId))
                    .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("outlet"));
            if (!brandId.equals(outlet.getBrandId())) {
                throw NotFoundOrAccessDeniedException.forResource("outlet");
            }
            if (outlet.getLegalEntityId() != null
                    && !outlet.getLegalEntityId().equals(brandLegalEntityId)) {
                throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_BRAND_OUTLET_MISMATCH);
            }
        }
        return brandLegalEntityId;
    }
}
