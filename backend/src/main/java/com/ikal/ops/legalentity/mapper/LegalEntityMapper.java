package com.ikal.ops.legalentity.mapper;

import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.dto.LegalEntityCertificateResponse;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface LegalEntityMapper {

    LegalEntityResponse toResponse(LegalEntity legalEntity);

    List<LegalEntityResponse> toResponses(List<LegalEntity> legalEntities);

    LegalEntityCertificateResponse toResponse(LegalEntityCertificate certificate);
}
