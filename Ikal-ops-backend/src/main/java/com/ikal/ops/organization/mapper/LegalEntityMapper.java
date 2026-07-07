package com.ikal.ops.organization.mapper;

import com.ikal.ops.organization.domain.LegalEntity;
import com.ikal.ops.organization.domain.LegalEntityCertificate;
import com.ikal.ops.organization.dto.LegalEntityCertificateResponse;
import com.ikal.ops.organization.dto.LegalEntityResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LegalEntityMapper {

    LegalEntityResponse toResponse(LegalEntity legalEntity);

    List<LegalEntityResponse> toResponses(List<LegalEntity> legalEntities);

    LegalEntityCertificateResponse toResponse(LegalEntityCertificate certificate);
}
