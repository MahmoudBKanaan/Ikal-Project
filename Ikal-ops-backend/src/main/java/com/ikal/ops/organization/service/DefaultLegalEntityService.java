package com.ikal.ops.organization.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.domain.LegalEntity;
import com.ikal.ops.organization.domain.LegalEntityCertificate;
import com.ikal.ops.organization.domain.LegalEntityStatus;
import com.ikal.ops.organization.dto.AddCertificateCommand;
import com.ikal.ops.organization.dto.CreateLegalEntityCommand;
import com.ikal.ops.organization.dto.LegalEntityCertificateResponse;
import com.ikal.ops.organization.dto.LegalEntityResponse;
import com.ikal.ops.organization.dto.LegalEntitySearchQuery;
import com.ikal.ops.organization.dto.UpdateLegalEntityCommand;
import com.ikal.ops.organization.mapper.LegalEntityMapper;
import com.ikal.ops.organization.repository.BrandRepository;
import com.ikal.ops.organization.repository.LegalEntityCertificateRepository;
import com.ikal.ops.organization.repository.LegalEntityRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DefaultLegalEntityService implements LegalEntityService {

    private static final String LEGAL_ENTITY_READ = "legal_entity.read";
    private static final String LEGAL_ENTITY_MANAGE = "legal_entity.manage";
    private static final String CERTIFICATE_MANAGE = "legal_entity.certificate.manage";

    private final LegalEntityRepository legalEntityRepository;
    private final LegalEntityCertificateRepository certificateRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final LegalEntityMapper legalEntityMapper;

    public DefaultLegalEntityService(
            LegalEntityRepository legalEntityRepository,
            LegalEntityCertificateRepository certificateRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            LegalEntityMapper legalEntityMapper) {
        this.legalEntityRepository = Objects.requireNonNull(legalEntityRepository, "legalEntityRepository is required");
        this.certificateRepository = Objects.requireNonNull(certificateRepository, "certificateRepository is required");
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.legalEntityMapper = Objects.requireNonNull(legalEntityMapper, "legalEntityMapper is required");
    }

    @Override
    @Transactional
    public LegalEntityResponse createLegalEntity(CreateLegalEntityCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(command.ikalCompanyId(), "ikalCompanyId is required");
        UUID brandId = Objects.requireNonNull(command.brandId(), "brandId is required");
        permissionService.require(user, LEGAL_ENTITY_MANAGE, RequiredScope.ikalCompany(companyId));

        Brand brand = brandRepository.findAccessibleById(brandId)
                .filter(foundBrand -> foundBrand.belongsToIkalCompany(companyId))
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));

        LegalEntity legalEntity = new LegalEntity(
                companyId,
                brand.getId(),
                command.legalNameEn(),
                command.legalNameAr(),
                command.commercialRegistrationNumber());
        legalEntity.updateVatNumber(command.vatRegistrationNumber());
        legalEntity.updateNationalAddress(command.nationalAddress());
        legalEntity.changeCity(command.city());
        if (StringUtils.hasText(command.countryCode())) {
            legalEntity.changeCountryCode(command.countryCode());
        }

        LegalEntity saved = legalEntityRepository.save(legalEntity);
        audit(saved, user, "legal_entity.created", "LEGAL_ENTITY", saved.getId());
        return legalEntityMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public LegalEntityResponse updateLegalEntity(UUID id, UpdateLegalEntityCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        LegalEntity legalEntity = loadLegalEntity(id);
        requireCompanyMembership(legalEntity, user);
        requireManage(user, legalEntity);

        legalEntity.rename(command.legalNameEn(), command.legalNameAr());
        legalEntity.updateVatNumber(command.vatRegistrationNumber());
        legalEntity.updateNationalAddress(command.nationalAddress());
        legalEntity.changeCity(command.city());
        if (StringUtils.hasText(command.countryCode())) {
            legalEntity.changeCountryCode(command.countryCode());
        }
        if (command.status() == LegalEntityStatus.ACTIVE) {
            legalEntity.activate();
        } else if (command.status() == LegalEntityStatus.SUSPENDED) {
            legalEntity.suspend(command.statusReason());
        }

        LegalEntity saved = legalEntityRepository.save(legalEntity);
        audit(saved, user, "legal_entity.updated", "LEGAL_ENTITY", saved.getId());
        return legalEntityMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LegalEntityResponse getLegalEntity(UUID id, CurrentUser user) {
        requireUser(user);
        LegalEntity legalEntity = loadLegalEntity(id);
        requireCompanyMembership(legalEntity, user);
        requireRead(user, legalEntity);
        return legalEntityMapper.toResponse(legalEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LegalEntityResponse> searchLegalEntities(LegalEntitySearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(query.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, LEGAL_ENTITY_READ, RequiredScope.ikalCompany(companyId));

        return legalEntityMapper.toResponses(
                legalEntityRepository.searchAccessible(
                        companyId,
                        query.brandId(),
                        query.status(),
                        optionalText(query.query())));
    }

    @Override
    @Transactional
    public LegalEntityCertificateResponse addCertificate(
            UUID legalEntityId,
            AddCertificateCommand command,
            CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        LegalEntity legalEntity = loadLegalEntity(legalEntityId);
        requireCompanyMembership(legalEntity, user);
        permissionService.require(user, CERTIFICATE_MANAGE, RequiredScope.legalEntity(legalEntity.getId()));

        LegalEntityCertificate certificate = new LegalEntityCertificate(
                legalEntity.getId(),
                command.type(),
                command.fileSecretRef(),
                command.issuedAt(),
                command.expiresAt());
        LegalEntityCertificate saved = certificateRepository.save(certificate);
        audit(legalEntity, user, "legal_entity.certificate.added", "LEGAL_ENTITY_CERTIFICATE", saved.getId());
        return legalEntityMapper.toResponse(saved);
    }

    private LegalEntity loadLegalEntity(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return legalEntityRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Legal entity not found"));
    }

    private void requireRead(CurrentUser user, LegalEntity legalEntity) {
        if (permissionService.hasPermission(
                user,
                LEGAL_ENTITY_READ,
                RequiredScope.ikalCompany(legalEntity.getIkalCompanyId()))) {
            return;
        }
        permissionService.require(user, LEGAL_ENTITY_READ, RequiredScope.legalEntity(legalEntity.getId()));
    }

    private void requireManage(CurrentUser user, LegalEntity legalEntity) {
        if (permissionService.hasPermission(
                user,
                LEGAL_ENTITY_MANAGE,
                RequiredScope.ikalCompany(legalEntity.getIkalCompanyId()))) {
            return;
        }
        permissionService.require(user, LEGAL_ENTITY_MANAGE, RequiredScope.legalEntity(legalEntity.getId()));
    }

    private static void requireCompanyMembership(LegalEntity legalEntity, CurrentUser user) {
        if (!legalEntity.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Legal entity not found");
        }
    }

    private static void requireUser(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
    }

    private void audit(LegalEntity legalEntity, CurrentUser user, String action, String resourceType, UUID resourceId) {
        auditService.record(AuditCommand.of(
                legalEntity.getIkalCompanyId(),
                legalEntity.getId(),
                user.userId(),
                action,
                resourceType,
                resourceId));
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
