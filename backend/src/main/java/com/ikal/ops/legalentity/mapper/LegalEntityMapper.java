package com.ikal.ops.legalentity.mapper;

import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.dto.LegalEntityCertificateResponse;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface LegalEntityMapper {

    @Mapping(target = "relatedBrands", expression = "java(java.util.List.of())")
    @Mapping(target = "relatedOutlets", expression = "java(java.util.List.of())")
    LegalEntityResponse toResponse(LegalEntity legalEntity);

    List<LegalEntityResponse> toResponses(List<LegalEntity> legalEntities);

    LegalEntityCertificateResponse toResponse(LegalEntityCertificate certificate);
}
