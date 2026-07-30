package com.ikal.ops.brand.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandPositioning;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.dto.BrandResponse;
import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class BrandMapperTest {

    private final BrandMapper mapper = Mappers.getMapper(BrandMapper.class);

    @Test
    void mapsBrandKnowledgeBaseFieldsToResponse() throws Exception {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        Brand brand = new Brand(companyId, "SH Hala", "SH Hala AR", "SHH", BrandType.RESTAURANT);
        UUID legalEntityId = UUID.randomUUID();
        brand.changePositioning(BrandPositioning.CORE);
        brand.updateDescription("Saudi food", "Saudi food AR");
        brand.assignLegalEntity(legalEntityId);
        setId(brand, brandId);

        BrandResponse response = mapper.toResponse(brand);

        assertThat(response.id()).isEqualTo(brandId);
        assertThat(response.ikalCompanyId()).isEqualTo(companyId);
        assertThat(response.legalEntityId()).isEqualTo(legalEntityId);
        assertThat(response.nameEn()).isEqualTo("SH Hala");
        assertThat(response.nameAr()).isEqualTo("SH Hala AR");
        assertThat(response.brandCode()).isEqualTo("SHH");
        assertThat(response.brandType()).isEqualTo(BrandType.RESTAURANT);
        assertThat(response.positioning()).isEqualTo(BrandPositioning.CORE);
        assertThat(response.descriptionEn()).isEqualTo("Saudi food");
        assertThat(response.descriptionAr()).isEqualTo("Saudi food AR");
        assertThat(response.status()).isEqualTo(BrandStatus.ACTIVE);

        Brand withoutLe = new Brand(companyId, "SHabab", "شباب", "SHABAB", BrandType.RESTAURANT);
        assertThat(mapper.toResponse(withoutLe).legalEntityId()).isNull();
    }

    @Test
    void mapsBrandListsToResponses() throws Exception {
        UUID firstId = UUID.randomUUID();
        UUID secondId = UUID.randomUUID();
        Brand first = brand(firstId, "SH Hala", "SHH", BrandType.RESTAURANT);
        Brand second = brand(secondId, "LasTapas", "LST", BrandType.CLOUD);

        List<BrandResponse> responses = mapper.toResponses(List.of(first, second));

        assertThat(responses).extracting(BrandResponse::id).containsExactly(firstId, secondId);
        assertThat(responses).extracting(BrandResponse::nameEn).containsExactly("SH Hala", "LasTapas");
        assertThat(responses).extracting(BrandResponse::brandType)
                .containsExactly(BrandType.RESTAURANT, BrandType.CLOUD);
    }

    private static Brand brand(UUID id, String nameEn, String brandCode, BrandType brandType) throws Exception {
        Brand brand = new Brand(UUID.randomUUID(), nameEn, nameEn + " AR", brandCode, brandType);
        setId(brand, id);
        return brand;
    }

    private static void setId(Object entity, UUID id) throws Exception {
        Field field = com.ikal.ops.common.domain.BaseEntity.class.getDeclaredField("id");
        field.setAccessible(true);
        field.set(entity, id);
    }
}
