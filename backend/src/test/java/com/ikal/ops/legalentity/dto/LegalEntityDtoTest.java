package com.ikal.ops.legalentity.dto;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ikal.ops.legalentity.domain.CertificateType;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.domain.LegalEntityCertificateStatus;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import jakarta.persistence.Entity;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class LegalEntityDtoTest {

    private static final List<Class<?>> LEGAL_ENTITY_DTOS = List.of(
            CreateLegalEntityRequest.class,
            UpdateLegalEntityRequest.class,
            LegalEntitySearchRequest.class,
            AddLegalEntityCertificateRequest.class,
            CreateLegalEntityCommand.class,
            UpdateLegalEntityCommand.class,
            LegalEntitySearchQuery.class,
            AddCertificateCommand.class,
            LegalEntityResponse.class,
            LegalEntityCertificateResponse.class);

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void knowledgeBaseLegalEntityDtosArePlainRecords() {
        assertThat(LEGAL_ENTITY_DTOS)
                .allSatisfy(dto -> {
                    assertThat(dto.isRecord()).isTrue();
                    assertThat(dto.getAnnotation(Entity.class)).isNull();
                    assertThat(dto.getRecordComponents()).isNotEmpty();
                });
    }

    @Test
    void requestDtosDeclareValidationForRequiredFields() {
        // brandId is optional — not in required validation set (SKB §1.3)
        assertThat(validator.validate(new CreateLegalEntityRequest(
                        null,
                        null,
                        "",
                        "",
                        "",
                        null,
                        null,
                        null,
                        "SAU")))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder(
                        "ikalCompanyId",
                        "legalNameEn",
                        "legalNameAr",
                        "countryCode")
                .doesNotContain("brandId", "commercialRegistrationNumber");

        assertThat(validator.validate(new CreateLegalEntityRequest(
                        UUID.randomUUID(),
                        null,
                        "Legal Name EN",
                        "Legal Name AR",
                        null,
                        null,
                        null,
                        null,
                        "SA")))
                .isEmpty();

        assertThat(validator.validate(new UpdateLegalEntityRequest(
                        "",
                        "",
                        null,
                        null,
                        null,
                        "SAU",
                        null,
                        null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("legalNameEn", "legalNameAr", "countryCode");

        assertThat(validator.validate(new LegalEntitySearchRequest(null, null, null, null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("ikalCompanyId");

        assertThat(validator.validate(new AddLegalEntityCertificateRequest(null, "", null, null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("type", "fileSecretRef", "issuedAt", "expiresAt");
    }

    @Test
    void requestDtosConvertToServiceCommandsAndQueries() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        LocalDate issuedAt = LocalDate.of(2026, 1, 1);
        LocalDate expiresAt = LocalDate.of(2026, 12, 31);

        CreateLegalEntityCommand createCommand = new CreateLegalEntityRequest(
                companyId,
                brandId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                "CR-100",
                "VAT-100",
                "Riyadh 123",
                "Riyadh",
                "SA").toCommand();
        UpdateLegalEntityCommand updateCommand = new UpdateLegalEntityRequest(
                "SH Hala Holding",
                "SH Hala Holding AR",
                "VAT-200",
                "Riyadh 456",
                "Jeddah",
                "SA",
                LegalEntityStatus.SUSPENDED,
                "renewal").toCommand();
        LegalEntitySearchQuery searchQuery = new LegalEntitySearchRequest(
                companyId,
                brandId,
                LegalEntityStatus.ACTIVE,
                " hala ").toQuery();
        AddCertificateCommand certificateCommand = new AddLegalEntityCertificateRequest(
                CertificateType.COMMERCIAL_REGISTRATION,
                "secret://cr",
                issuedAt,
                expiresAt).toCommand();

        assertThat(createCommand.ikalCompanyId()).isEqualTo(companyId);
        assertThat(createCommand.brandId()).isEqualTo(brandId);
        assertThat(updateCommand.status()).isEqualTo(LegalEntityStatus.SUSPENDED);
        assertThat(searchQuery.status()).isEqualTo(LegalEntityStatus.ACTIVE);
        assertThat(searchQuery.query()).isEqualTo("hala");
        assertThat(certificateCommand.type()).isEqualTo(CertificateType.COMMERCIAL_REGISTRATION);
    }

    @Test
    void validRequestDtosPassValidation() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();

        assertThat(validator.validate(new CreateLegalEntityRequest(
                companyId,
                brandId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                "CR-100",
                "VAT-100",
                "Riyadh 123",
                "Riyadh",
                "SA"))).isEmpty();
        assertThat(validator.validate(new UpdateLegalEntityRequest(
                "SH Hala Holding",
                "SH Hala Holding AR",
                null,
                null,
                null,
                "SA",
                LegalEntityStatus.ACTIVE,
                null))).isEmpty();
        assertThat(validator.validate(new LegalEntitySearchRequest(companyId, brandId, null, null))).isEmpty();
        assertThat(validator.validate(new AddLegalEntityCertificateRequest(
                CertificateType.VAT_REGISTRATION,
                "secret://vat",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31)))).isEmpty();
    }

    @Test
    void certificateRequestRejectsInvalidDateRange() {
        assertThatThrownBy(() -> new AddLegalEntityCertificateRequest(
                        CertificateType.VAT_REGISTRATION,
                        "secret://vat",
                        LocalDate.of(2026, 12, 31),
                        LocalDate.of(2026, 1, 1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("expiresAt must be on or after issuedAt");
    }

    @Test
    void responseDtosMapDomainValuesWithoutExposingEntities() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID legalEntityId = UUID.randomUUID();
        UUID certificateId = UUID.randomUUID();
        LegalEntity legalEntity = new LegalEntity(
                companyId,
                brandId,
                "SH Hala Trading",
                "SH Hala Trading AR",
                "CR-100");
        legalEntity.updateVatNumber("VAT-100");
        legalEntity.updateNationalAddress("Riyadh 123");
        legalEntity.changeCity("Riyadh");
        setId(legalEntity, legalEntityId);
        LegalEntityCertificate certificate = new LegalEntityCertificate(
                legalEntityId,
                CertificateType.ZATCA,
                "secret://zatca",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 12, 31));
        setId(certificate, certificateId);

        LegalEntityResponse legalEntityResponse = LegalEntityResponse.from(legalEntity);
        LegalEntityCertificateResponse certificateResponse = LegalEntityCertificateResponse.from(certificate);

        assertThat(legalEntityResponse.id()).isEqualTo(legalEntityId);
        assertThat(legalEntityResponse.ikalCompanyId()).isEqualTo(companyId);
        assertThat(legalEntityResponse.brandId()).isEqualTo(brandId);
        assertThat(legalEntityResponse.vatRegistrationNumber()).isEqualTo("VAT-100");
        assertThat(legalEntityResponse.status()).isEqualTo(LegalEntityStatus.ACTIVE);
        assertThat(certificateResponse.id()).isEqualTo(certificateId);
        assertThat(certificateResponse.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(certificateResponse.type()).isEqualTo(CertificateType.ZATCA);
        assertThat(certificateResponse.status()).isEqualTo(LegalEntityCertificateStatus.ACTIVE);
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
