package com.ikal.ops.legalentity.service;

import com.ikal.ops.accounting.domain.InvoiceProblemCode;
import com.ikal.ops.accounting.domain.InvoiceProblemException;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.zatca.domain.ZatcaProfile;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class LegalEntityInvoiceReadinessValidator {

    public void requireReady(LegalEntity legalEntity, ZatcaProfile profile, boolean productionRequired) {
        if (legalEntity == null) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_MISSING);
        }
        if (legalEntity.getStatus() != LegalEntityStatus.ACTIVE) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_NOT_ACTIVE);
        }
        if (!StringUtils.hasText(legalEntity.getVatRegistrationNumber())) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_VAT_NUMBER_MISSING);
        }
        if (!StringUtils.hasText(legalEntity.getStreet())
                || !StringUtils.hasText(legalEntity.getBuildingNumber())
                || !StringUtils.hasText(legalEntity.getCity())
                || !StringUtils.hasText(legalEntity.getPostalCode())
                || !StringUtils.hasText(legalEntity.getCountryCode())) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_ADDRESS_INCOMPLETE);
        }
        if (profile == null || !"ACTIVE".equals(profile.getStatus())) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_ZATCA_PROFILE_MISSING);
        }
        if (productionRequired && !profile.isProductionApproved()) {
            throw new InvoiceProblemException(InvoiceProblemCode.LEGAL_ENTITY_NOT_PRODUCTION_APPROVED);
        }
    }
}
