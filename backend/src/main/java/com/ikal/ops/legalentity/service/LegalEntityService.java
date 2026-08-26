package com.ikal.ops.legalentity.service;

import com.ikal.ops.legalentity.dto.AddCertificateCommand;
import com.ikal.ops.legalentity.dto.CreateLegalEntityCommand;
import com.ikal.ops.legalentity.dto.LegalEntityCertificateResponse;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import com.ikal.ops.legalentity.dto.LegalEntitySearchQuery;
import com.ikal.ops.legalentity.dto.UpdateLegalEntityCommand;
import com.ikal.ops.security.CurrentUser;
import java.util.List;
import java.util.UUID;

public interface LegalEntityService {

    LegalEntityResponse createLegalEntity(CreateLegalEntityCommand command, CurrentUser user);

    LegalEntityResponse updateLegalEntity(UUID id, UpdateLegalEntityCommand command, CurrentUser user);

    LegalEntityResponse getLegalEntity(UUID id, CurrentUser user);

    List<LegalEntityResponse> searchLegalEntities(LegalEntitySearchQuery query, CurrentUser user);

    LegalEntityResponse activateLegalEntity(UUID id, CurrentUser user);

    LegalEntityResponse deactivateLegalEntity(UUID id, String reason, CurrentUser user);

    LegalEntityCertificateResponse addCertificate(
            UUID legalEntityId,
            AddCertificateCommand command,
            CurrentUser user);
}
