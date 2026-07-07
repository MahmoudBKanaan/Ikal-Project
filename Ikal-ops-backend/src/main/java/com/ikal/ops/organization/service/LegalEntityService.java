package com.ikal.ops.organization.service;

import com.ikal.ops.organization.dto.AddCertificateCommand;
import com.ikal.ops.organization.dto.CreateLegalEntityCommand;
import com.ikal.ops.organization.dto.LegalEntityCertificateResponse;
import com.ikal.ops.organization.dto.LegalEntityResponse;
import com.ikal.ops.organization.dto.LegalEntitySearchQuery;
import com.ikal.ops.organization.dto.UpdateLegalEntityCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface LegalEntityService {

    LegalEntityResponse createLegalEntity(CreateLegalEntityCommand command, CurrentUser user);

    LegalEntityResponse updateLegalEntity(UUID id, UpdateLegalEntityCommand command, CurrentUser user);

    LegalEntityResponse getLegalEntity(UUID id, CurrentUser user);

    List<LegalEntityResponse> searchLegalEntities(LegalEntitySearchQuery query, CurrentUser user);

    LegalEntityCertificateResponse addCertificate(
            UUID legalEntityId,
            AddCertificateCommand command,
            CurrentUser user);
}
