package com.ikal.ops.organization.dto;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.domain.BrandPositioning;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.domain.BrandType;
import jakarta.persistence.Entity;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BrandDtoTest {

    private static final List<Class<?>> BRAND_DTOS = List.of(
            CreateBrandRequest.class,
            UpdateBrandRequest.class,
            BrandSearchRequest.class,
            CreateBrandCommand.class,
            UpdateBrandCommand.class,
            BrandSearchQuery.class,
            BrandResponse.class);

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void knowledgeBaseBrandDtosArePlainRecords() {
        assertThat(BRAND_DTOS)
                .allSatisfy(dto -> {
                    assertThat(dto.isRecord()).isTrue();
                    assertThat(dto.getAnnotation(Entity.class)).isNull();
                    assertThat(dto.getRecordComponents()).isNotEmpty();
                });
    }

    @Test
    void requestDtosDeclareValidationForRequiredFields() {
        assertThat(validator.validate(new CreateBrandRequest(
                        null,
                        "",
                        "",
                        "",
                        null,
                        null,
                        null,
                        null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("ikalCompanyId", "nameEn", "nameAr", "brandCode", "brandType");

        assertThat(validator.validate(new UpdateBrandRequest(
                        "",
                        "",
                        null,
                        null,
                        null,
                        null,
                        null,
                        null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactlyInAnyOrder("nameEn", "nameAr", "brandType");

        assertThat(validator.validate(new BrandSearchRequest(null, null, null, null, null)))
                .extracting(violation -> violation.getPropertyPath().toString())
                .containsExactly("ikalCompanyId");
    }

    @Test
    void requestDtosConvertToServiceCommandsAndQueries() {
        UUID companyId = UUID.randomUUID();

        CreateBrandCommand createCommand = new CreateBrandRequest(
                companyId,
                "SH Hala",
                "SH Hala AR",
                "SHH",
                BrandType.RESTAURANT,
                BrandPositioning.CORE,
                "Saudi food",
                "Saudi food AR").toCommand();
        UpdateBrandCommand updateCommand = new UpdateBrandRequest(
                "LasTapas",
                "LasTapas AR",
                BrandType.CLOUD,
                BrandPositioning.PREMIUM,
                "Cloud kitchen brand",
                "Cloud kitchen brand AR",
                BrandStatus.INACTIVE,
                "seasonal maintenance").toCommand();
        BrandSearchQuery searchQuery = new BrandSearchRequest(
                companyId,
                BrandType.RESTAURANT,
                BrandPositioning.CORE,
                BrandStatus.ACTIVE,
                " hala ").toQuery();

        assertThat(createCommand.ikalCompanyId()).isEqualTo(companyId);
        assertThat(createCommand.nameEn()).isEqualTo("SH Hala");
        assertThat(createCommand.brandCode()).isEqualTo("SHH");
        assertThat(createCommand.brandType()).isEqualTo(BrandType.RESTAURANT);
        assertThat(createCommand.positioning()).isEqualTo(BrandPositioning.CORE);
        assertThat(updateCommand.brandType()).isEqualTo(BrandType.CLOUD);
        assertThat(updateCommand.status()).isEqualTo(BrandStatus.INACTIVE);
        assertThat(searchQuery.positioning()).isEqualTo(BrandPositioning.CORE);
        assertThat(searchQuery.query()).isEqualTo("hala");
    }

    @Test
    void validRequestDtosPassValidation() {
        UUID companyId = UUID.randomUUID();

        assertThat(validator.validate(new CreateBrandRequest(
                companyId,
                "SH Hala",
                "SH Hala AR",
                "SHH",
                BrandType.RESTAURANT,
                BrandPositioning.CORE,
                null,
                null))).isEmpty();
        assertThat(validator.validate(new UpdateBrandRequest(
                "SH Hala",
                "SH Hala AR",
                BrandType.RESTAURANT,
                null,
                null,
                null,
                BrandStatus.ACTIVE,
                null))).isEmpty();
        assertThat(validator.validate(new BrandSearchRequest(companyId, null, null, null, " "))).isEmpty();
    }

    @Test
    void responseDtoMapsDomainValuesWithoutExposingEntity() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Brand brand = new Brand(companyId, "SH Hala", "SH Hala AR", "SHH", BrandType.RESTAURANT);
        brand.changePositioning(BrandPositioning.CORE);
        brand.updateDescription("Saudi food", "Saudi food AR");
        setId(brand, brandId);

        BrandResponse response = BrandResponse.from(brand);

        assertThat(response.id()).isEqualTo(brandId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.nameEn()).isEqualTo("SH Hala");
        assertThat(response.nameAr()).isEqualTo("SH Hala AR");
        assertThat(response.brandCode()).isEqualTo("SHH");
        assertThat(response.brandType()).isEqualTo(BrandType.RESTAURANT);
        assertThat(response.positioning()).isEqualTo(BrandPositioning.CORE);
        assertThat(response.descriptionEn()).isEqualTo("Saudi food");
        assertThat(response.descriptionAr()).isEqualTo("Saudi food AR");
        assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
