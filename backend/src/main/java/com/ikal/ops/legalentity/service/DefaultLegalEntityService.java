package com.ikal.ops.legalentity.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.common.dto.RelatedOrganizationRef;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.domain.LegalEntityCertificate;
import com.ikal.ops.legalentity.domain.LegalEntityStatus;
import com.ikal.ops.legalentity.dto.AddCertificateCommand;
import com.ikal.ops.legalentity.dto.CreateLegalEntityCommand;
import com.ikal.ops.legalentity.dto.LegalEntityCertificateResponse;
import com.ikal.ops.legalentity.dto.LegalEntityResponse;
import com.ikal.ops.legalentity.dto.LegalEntitySearchQuery;
import com.ikal.ops.legalentity.dto.UpdateLegalEntityCommand;
import com.ikal.ops.legalentity.mapper.LegalEntityMapper;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.repository.LegalEntityCertificateRepository;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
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
    private final OutletRepository outletRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final LegalEntityMapper legalEntityMapper;

    public DefaultLegalEntityService(
            LegalEntityRepository legalEntityRepository,
            LegalEntityCertificateRepository certificateRepository,
            BrandRepository brandRepository,
            OutletRepository outletRepository,
            PermissionService permissionService,
            AuditService auditService,
            LegalEntityMapper legalEntityMapper) {
        this.legalEntityRepository = Objects.requireNonNull(legalEntityRepository, "legalEntityRepository is required");
        this.certificateRepository = Objects.requireNonNull(certificateRepository, "certificateRepository is required");
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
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
        // Ensure legal_entities has no mandatory brand relationship (SKB §1.3 / §18.2).
        UUID brandId = command.brandId();
        permissionService.require(user, LEGAL_ENTITY_MANAGE, RequiredScope.ikalCompany(companyId));

        Brand brand = null;
        if (brandId != null) {
            brand = brandRepository.findAccessibleById(brandId)
                    .filter(foundBrand -> foundBrand.belongsToIkalCompany(companyId))
                    .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        }

        LegalEntity legalEntity = new LegalEntity(
                companyId,
                null,
                command.legalNameEn(),
                command.legalNameAr(),
                command.commercialRegistrationNumber());
        legalEntity.updateVatNumber(command.vatRegistrationNumber());
        legalEntity.updateNationalAddress(command.nationalAddress());
        applyLocation(legalEntity, command.city(), command.cityId(), command.neighborhoodId());
        if (StringUtils.hasText(command.countryCode())) {
            legalEntity.changeCountryCode(command.countryCode());
        }

        LegalEntity saved = legalEntityRepository.save(legalEntity);
        // Preferred ownership: brand → legal entity. LE may exist with no brand at all.
        if (brand != null) {
            brand.assignLegalEntity(saved.getId());
            brandRepository.save(brand);
        }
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
        LegalEntityAuditSnapshot before = LegalEntityAuditSnapshot.capture(legalEntity);

        legalEntity.rename(command.legalNameEn(), command.legalNameAr());
        legalEntity.updateVatNumber(command.vatRegistrationNumber());
        legalEntity.updateNationalAddress(command.nationalAddress());
        applyLocation(legalEntity, command.city(), command.cityId(), command.neighborhoodId());
        if (StringUtils.hasText(command.countryCode())) {
            legalEntity.changeCountryCode(command.countryCode());
        }
        if (command.status() != null) {
            legalEntity.changeStatus(command.status(), command.statusReason());
        }

        LegalEntity saved = legalEntityRepository.save(legalEntity);
        Set<String> changedFields = before.changedFields(saved);
        if (!changedFields.isEmpty()) {
            auditService.recordLegalEntityUpdated(
                    saved.getIkalCompanyId(), saved.getId(), user.userId(), changedFields);
        }
        return legalEntityMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LegalEntityResponse getLegalEntity(UUID id, CurrentUser user) {
        requireUser(user);
        LegalEntity legalEntity = loadLegalEntity(id);
        requireCompanyMembership(legalEntity, user);
        requireRead(user, legalEntity);
        return enrich(legalEntity);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LegalEntityResponse> searchLegalEntities(LegalEntitySearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(query.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, LEGAL_ENTITY_READ, RequiredScope.ikalCompany(companyId));

        return legalEntityRepository.searchAccessible(
                        companyId, query.brandId(), query.status(), optionalText(query.query()))
                .stream()
                .filter(entity -> hasReadScope(user, entity))
                .map(this::enrich)
                .toList();
    }

    @Override
    @Transactional
    public LegalEntityResponse activateLegalEntity(UUID id, CurrentUser user) {
        requireUser(user);
        LegalEntity legalEntity = loadLegalEntity(id);
        requireCompanyMembership(legalEntity, user);
        requireManage(user, legalEntity);
        legalEntity.activate();
        LegalEntity saved = legalEntityRepository.save(legalEntity);
        audit(saved, user, "legal_entity.activated", "LEGAL_ENTITY", saved.getId());
        return enrich(saved);
    }

    @Override
    @Transactional
    public LegalEntityResponse deactivateLegalEntity(UUID id, String reason, CurrentUser user) {
        requireUser(user);
        LegalEntity legalEntity = loadLegalEntity(id);
        requireCompanyMembership(legalEntity, user);
        requireManage(user, legalEntity);
        legalEntity.suspend(reason);
        LegalEntity saved = legalEntityRepository.save(legalEntity);
        audit(saved, user, "legal_entity.deactivated", "LEGAL_ENTITY", saved.getId());
        return enrich(saved);
    }

    private LegalEntityResponse enrich(LegalEntity legalEntity) {
        List<RelatedOrganizationRef> brands = brandRepository
                .findAccessibleByLegalEntityId(legalEntity.getId())
                .stream()
                .map(brand -> new RelatedOrganizationRef(
                        brand.getId(),
                        brand.getNameEn(),
                        brand.getNameAr(),
                        brand.getStatus().name(),
                        brand.getBrandCode()))
                .toList();
        List<RelatedOrganizationRef> outlets = outletRepository
                .findAccessibleByLegalEntityId(legalEntity.getId())
                .stream()
                .map(outlet -> new RelatedOrganizationRef(
                        outlet.getId(),
                        outlet.getNameEn(),
                        outlet.getNameAr(),
                        outlet.getStatus().name(),
                        null))
                .toList();
        return LegalEntityResponse.from(legalEntity, brands, outlets);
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
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("legalEntity"));
    }

    private static void applyLocation(
            LegalEntity legalEntity, String legacyCity, UUID cityId, UUID neighborhoodId) {
        if (cityId != null) legalEntity.changeCanonicalLocation(cityId, neighborhoodId);
        else legalEntity.changeCity(legacyCity);
    }

    private void requireRead(CurrentUser user, LegalEntity legalEntity) {
        if (!hasReadScope(user, legalEntity)) {
            throw NotFoundOrAccessDeniedException.forResource("legalEntity");
        }
    }

    private boolean hasReadScope(CurrentUser user, LegalEntity legalEntity) {
        return user.hasPermission(LEGAL_ENTITY_READ)
                && (hasExplicitCompanyScope(user, legalEntity.getIkalCompanyId())
                    || user.hasScope(com.ikal.ops.security.ScopeType.LEGAL_ENTITY, legalEntity.getId()));
    }

    private boolean hasExplicitCompanyScope(CurrentUser user, UUID companyId) {
        return user.isCeo() || user.scopes().stream()
                .anyMatch(scope -> scope.type() == com.ikal.ops.security.ScopeType.IKAL_COMPANY
                        && scope.resourceId().equals(companyId));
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
            throw NotFoundOrAccessDeniedException.forResource("legalEntity");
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

    private record LegalEntityAuditSnapshot(
            String legalNameEn,
            String legalNameAr,
            String vatRegistrationNumber,
            String nationalAddress,
            String city,
            String countryCode,
            LegalEntityStatus status) {

        private static LegalEntityAuditSnapshot capture(LegalEntity legalEntity) {
            return new LegalEntityAuditSnapshot(
                    legalEntity.getLegalNameEn(),
                    legalEntity.getLegalNameAr(),
                    legalEntity.getVatRegistrationNumber(),
                    legalEntity.getNationalAddress(),
                    legalEntity.getCity(),
                    legalEntity.getCountryCode(),
                    legalEntity.getStatus());
        }

        private Set<String> changedFields(LegalEntity legalEntity) {
            Set<String> fields = new TreeSet<>();
            addIfChanged(fields, "legalNameEn", legalNameEn, legalEntity.getLegalNameEn());
            addIfChanged(fields, "legalNameAr", legalNameAr, legalEntity.getLegalNameAr());
            addIfChanged(
                    fields,
                    "vatRegistrationNumber",
                    vatRegistrationNumber,
                    legalEntity.getVatRegistrationNumber());
            addIfChanged(fields, "nationalAddress", nationalAddress, legalEntity.getNationalAddress());
            addIfChanged(fields, "city", city, legalEntity.getCity());
            addIfChanged(fields, "countryCode", countryCode, legalEntity.getCountryCode());
            addIfChanged(fields, "status", status, legalEntity.getStatus());
            return fields;
        }

        private static void addIfChanged(Set<String> fields, String field, Object before, Object after) {
            if (!Objects.equals(before, after)) {
                fields.add(field);
            }
        }
    }
}
