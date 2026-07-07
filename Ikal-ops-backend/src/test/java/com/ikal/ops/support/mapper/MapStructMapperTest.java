package com.ikal.ops.support.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

class MapStructMapperTest {

    @Test
    void mapStructGeneratesMapperImplementation() {
        CompanyMapper mapper = Mappers.getMapper(CompanyMapper.class);

        CompanyResponse response = mapper.toResponse(new CompanyEntity("IKAL", "Ikal Operations"));

        assertThat(response.code()).isEqualTo("IKAL");
        assertThat(response.displayName()).isEqualTo("Ikal Operations");
    }

    @Mapper
    interface CompanyMapper {

        @Mapping(source = "nameEn", target = "displayName")
        CompanyResponse toResponse(CompanyEntity entity);
    }

    record CompanyEntity(String code, String nameEn) {
    }

    record CompanyResponse(String code, String displayName) {
    }
}
