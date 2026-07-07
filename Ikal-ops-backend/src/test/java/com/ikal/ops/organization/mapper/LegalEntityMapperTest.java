package com.ikal.ops.organization.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.organization.domain.CertificateType;
import com.ikal.ops.organization.domain.LegalEntity;
import com.ikal.ops.organization.domain.LegalEntityCertificate;
import com.ikal.ops.organization.domain.LegalEntityCertificateStatus;
import com.ikal.ops.organization.domain.LegalEntityStatus;
import com.ikal.ops.organization.dto.LegalEntityCertificateResponse;
import com.ikal.ops.organization.dto.LegalEntityResponse;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class LegalEntityMapperTest {

    private final LegalEntityMapper mapper = Mappers.getMapper(LegalEntityMapper.class);

    @Test
    void mapsLegalEntityKnowledgeBaseFieldsToResponse() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        LegalEntity legalEntity = new LegalEntity(
                companyId,
                brandId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                "CR-100");
        legalEntity.updateVatNumber("VAT-100");
        legalEntity.updateNationalAddress("Riyadh 123");
        legalEntity.changeCity("Riyadh");
        legalEntity.changeCountryCode("sa");
        setId(legalEntity, legalEntityId);

        LegalEntityResponse response = mapper.toResponse(legalEntity);

        assertThat(response.id()).isEqualTo(legalEntityId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.brandId()).isEqualTo(brandId);
        assertThat(response.legalNameEn()).isEqualTo("SH Hala Trading");
        assertThat(response.legalNameAr()).isEqualTo("SH Hala Trading AR");
        assertThat(response.commercialRegistrationNumber()).isEqualTo("CR-100");
        assertThat(response.vatRegistrationNumber()).isEqualTo("VAT-100");
        assertThat(response.nationalAddress()).isEqualTo("Riyadh 123");
        assertThat(response.city()).isEqualTo("Riyadh");
        assertThat(response.countryCode()).isEqualTo("SA");
        assertThat(response.status()).isEqualTo(LegalEntityStatus.ACTIVE);
    }

    @Test
    void mapsLegalEntityListsToResponses() throws Exception {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        LegalEntity first = legalEntity(firstId, "SH Hala Trading", "CR-100");
        LegalEntity second = legalEntity(secondId, "LasTapas Trading", "CR-200");

        List<LegalEntityResponse> responses = mapper.toResponses(List.of(first, second));

        assertThat(responses).extracting(LegalEntityResponse::id).containsExactly(firstId, secondId);
        assertThat(responses).extracting(LegalEntityResponse::legalNameEn)
                .containsExactly("SH Hala Trading", "LasTapas Trading");
    }

    @Test
    void mapsCertificateKnowledgeBaseFieldsToResponse() throws Exception {
        UUID legalEntityId = UUID.randomUUID();
        UUID certificateId = UUID.randomUUID();
        LegalEntityCertificate certificate = new LegalEntityCertificate(
                legalEntityId,
                CertificateType.ZATCA,
                "secret/zatca",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31));
        setId(certificate, certificateId);

        LegalEntityCertificateResponse response = mapper.toResponse(certificate);

        assertThat(response.id()).isEqualTo(certificateId);
        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.type()).isEqualTo(CertificateType.ZATCA);
        assertThat(response.fileSecretRef()).isEqualTo("secret/zatca");
        assertThat(response.issuedAt()).isEqualTo(LocalDate.of(2026, 1, 1));
        assertThat(response.expiresAt()).isEqualTo(LocalDate.of(2026, 12, 31));
        assertThat(response.status()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);
    }

    private static LegalEntity legalEntity(UUID id, String legalNameEn, String commercialRegistrationNumber)
            throws Exception {
        LegalEntity legalEntity = new LegalEntity(
                UUID.randomUUID(),
                UUID.randomUUID(),
                legalNameEn,
                legalNameEn + " AR",
                commercialRegistrationNumber);
        setId(legalEntity, id);
        return legalEntity;
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
