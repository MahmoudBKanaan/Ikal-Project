package com.ikal.ops.brand.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandDestination;
import com.ikal.ops.brand.domain.BrandStatus;
import com.ikal.ops.brand.dto.BrandDestinationResponse;
import com.ikal.ops.brand.dto.BrandResponse;
import com.ikal.ops.brand.dto.BrandSearchQuery;
import com.ikal.ops.brand.dto.BrandSummary;
import com.ikal.ops.brand.dto.CreateBrandCommand;
import com.ikal.ops.brand.dto.UpdateBrandCommand;
import com.ikal.ops.brand.dto.UpsertBrandDestinationRequest;
import com.ikal.ops.brand.mapper.BrandMapper;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.brand.repository.BrandDestinationRepository;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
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
public class DefaultBrandService implements BrandService {

    private static final String BRAND_READ = "brand.read";
    private static final String BRAND_MANAGE = "brand.manage";

    private final BrandRepository brandRepository;
    private final BrandDestinationRepository destinationRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final BrandMapper brandMapper;

    public DefaultBrandService(
            BrandRepository brandRepository,
            BrandDestinationRepository destinationRepository,
            LegalEntityRepository legalEntityRepository,
            PermissionService permissionService,
            AuditService auditService,
            BrandMapper brandMapper) {
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.destinationRepository =
                Objects.requireNonNull(destinationRepository, "destinationRepository is required");
        this.legalEntityRepository =
                Objects.requireNonNull(legalEntityRepository, "legalEntityRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.brandMapper = Objects.requireNonNull(brandMapper, "brandMapper is required");
    }

    @Override
    @Transactional
    public BrandResponse createBrand(CreateBrandCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(command.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, BRAND_MANAGE, RequiredScope.ikalCompany(companyId));

        Brand brand = new Brand(
                companyId,
                command.nameEn(),
                command.nameAr(),
                command.brandCode(),
                command.brandType());
        brand.changePositioning(command.positioning());
        brand.updateDescription(command.descriptionEn(), command.descriptionAr());
        // Ensure a brand can exist without legal entity data (null legalEntityId is valid).
        // Ensure Brand can link to a legal entity when needed (optional create-time link only).
        if (command.legalEntityId() != null) {
            brand.assignLegalEntity(
                    resolveLegalEntityForCompany(command.legalEntityId(), companyId).getId());
        }

        Brand saved = brandRepository.save(brand);
        audit(saved, user, "brand.created");
        return brandMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public BrandResponse updateBrand(UUID id, UpdateBrandCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        Brand brand = loadBrand(id);
        requireCompanyMembership(brand, user);
        requireManage(user, brand);
        BrandAuditSnapshot before = BrandAuditSnapshot.capture(brand);

        brand.rename(command.nameEn(), command.nameAr());
        brand.changeBrandType(command.brandType());
        brand.changePositioning(command.positioning());
        brand.updateDescription(command.descriptionEn(), command.descriptionAr());
        if (command.status() != null) {
            brand.changeStatus(command.status(), command.statusReason());
        }
        // Ensure Brand can link to a legal entity when needed (update-time link / clear).
        if (command.clearLegalEntity()) {
            brand.clearLegalEntity();
        } else if (command.legalEntityId() != null) {
            brand.assignLegalEntity(
                    resolveLegalEntityForCompany(command.legalEntityId(), brand.getIkalCompanyId()).getId());
        }

        Brand saved = brandRepository.save(brand);
        Set<String> changedFields = before.changedFields(saved);
        if (!changedFields.isEmpty()) {
            auditService.recordBrandUpdated(
                    saved.getIkalCompanyId(),
                    saved.getLegalEntityId(),
                    saved.getId(),
                    user.userId(),
                    changedFields);
        }
        return brandMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public BrandResponse activateBrand(UUID id, CurrentUser user) {
        requireUser(user);
        Brand brand = loadBrand(id);
        requireCompanyMembership(brand, user);
        requireManage(user, brand);
        if (brand.getStatus() == BrandStatus.ACTIVE) {
            return brandMapper.toResponse(brand);
        }

        brand.activate();
        Brand saved = brandRepository.save(brand);
        audit(saved, user, "brand.activated");
        return brandMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public BrandResponse deactivateBrand(UUID id, String reason, CurrentUser user) {
        requireUser(user);
        Brand brand = loadBrand(id);
        requireCompanyMembership(brand, user);
        requireManage(user, brand);
        boolean alreadyInactive = brand.getStatus() == BrandStatus.INACTIVE;
        brand.deactivate(reason);
        if (alreadyInactive) {
            return brandMapper.toResponse(brand);
        }

        Brand saved = brandRepository.save(brand);
        audit(saved, user, "brand.deactivated");
        return brandMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public BrandResponse getBrand(UUID id, CurrentUser user) {
        requireUser(user);
        Brand brand = loadBrand(id);
        requireCompanyMembership(brand, user);
        requireRead(user, brand);
        return brandMapper.toResponse(brand);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BrandResponse> searchBrands(BrandSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(query.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, BRAND_READ, RequiredScope.ikalCompany(companyId));

        // Ensure one legal entity can own multiple brands — filter returns List, not single row.
        return brandMapper.toResponses(brandRepository.searchAccessible(
                        companyId, query.legalEntityId(), query.brandType(), query.positioning(),
                        query.status(), optionalText(query.query())).stream()
                .filter(brand -> hasReadScope(user, brand))
                .toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<BrandSummary> searchBrandSummaries(BrandSearchQuery query, CurrentUser user) {
        return searchBrands(query, user).stream()
                .map(response -> {
                    if (response.legalEntityId() == null) {
                        return BrandSummary.from(response, null, null);
                    }
                    LegalEntity legalEntity = resolveLegalEntityForCompany(
                            response.legalEntityId(), response.ikalCompanyId());
                    return BrandSummary.from(
                            response, legalEntity.getLegalNameEn(), legalEntity.getLegalNameAr());
                })
                .toList();
    }

    private LegalEntity resolveLegalEntityForCompany(UUID legalEntityId, UUID companyId) {
        // No uniqueness check: one LE may already own other brands (SKB multi-brand ownership).
        return legalEntityRepository.findAccessibleById(legalEntityId)
                .filter(legalEntity -> legalEntity.belongsToIkalCompany(companyId))
                .orElseThrow(() -> new IllegalArgumentException("Legal entity not found"));
    }

    private Brand loadBrand(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return brandRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    private void requireRead(CurrentUser user, Brand brand) {
        if (!hasReadScope(user, brand)) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
    }

    private boolean hasReadScope(CurrentUser user, Brand brand) {
        return user.hasPermission(BRAND_READ)
                && (hasExplicitCompanyScope(user, brand.getIkalCompanyId())
                    || user.hasScope(com.ikal.ops.security.ScopeType.BRAND, brand.getId()));
    }

    private static boolean hasExplicitCompanyScope(CurrentUser user, UUID companyId) {
        return user.isCeo() || user.scopes().stream()
                .anyMatch(scope -> scope.type() == com.ikal.ops.security.ScopeType.IKAL_COMPANY
                        && scope.resourceId().equals(companyId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BrandDestinationResponse> listDestinations(UUID brandId, CurrentUser user) {
        Brand brand = loadReadableBrand(brandId, user);
        return destinationRepository.findAccessibleByBrandId(brand.getId()).stream()
                .map(BrandDestinationResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public BrandDestinationResponse createDestination(
            UUID brandId, UpsertBrandDestinationRequest request, CurrentUser user) {
        Brand brand = loadManagedBrand(brandId, user);
        BrandDestination destination = new BrandDestination(
                brand.getId(),
                request.destinationType(),
                request.url(),
                request.labelEn(),
                request.labelAr(),
                request.sortOrder());
        if (request.status() != null) {
            destination.changeStatus(request.status());
        }
        destination.markCreated(user.userId());
        BrandDestination saved = destinationRepository.save(destination);
        audit(brand, user, "brand.destination.created");
        return BrandDestinationResponse.from(saved);
    }

    @Override
    @Transactional
    public BrandDestinationResponse updateDestination(
            UUID brandId, UUID destinationId, UpsertBrandDestinationRequest request, CurrentUser user) {
        Brand brand = loadManagedBrand(brandId, user);
        BrandDestination destination = destinationRepository
                .findAccessibleById(destinationId)
                .filter(found -> found.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Brand destination not found"));
        if (request.version() != null && !Objects.equals(destination.getVersion(), request.version())) {
            throw new jakarta.persistence.OptimisticLockException("Brand destination version is stale");
        }
        destination.replace(
                request.destinationType(),
                request.url(),
                request.labelEn(),
                request.labelAr(),
                request.sortOrder());
        if (request.status() != null) {
            destination.changeStatus(request.status());
        }
        destination.markUpdated(user.userId());
        return BrandDestinationResponse.from(destinationRepository.save(destination));
    }

    @Override
    @Transactional
    public void deleteDestination(UUID brandId, UUID destinationId, CurrentUser user) {
        Brand brand = loadManagedBrand(brandId, user);
        BrandDestination destination = destinationRepository
                .findAccessibleById(destinationId)
                .filter(found -> found.getBrandId().equals(brand.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Brand destination not found"));
        destination.markDeleted(user.userId());
        destinationRepository.save(destination);
        audit(brand, user, "brand.destination.deleted");
    }

    private Brand loadReadableBrand(UUID id, CurrentUser user) {
        requireUser(user);
        Brand brand = brandRepository
                .findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        requireCompanyMembership(brand, user);
        requireRead(user, brand);
        return brand;
    }

    private Brand loadManagedBrand(UUID id, CurrentUser user) {
        requireUser(user);
        Brand brand = brandRepository
                .findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
        requireCompanyMembership(brand, user);
        requireManage(user, brand);
        return brand;
    }

    private void requireManage(CurrentUser user, Brand brand) {
        if (permissionService.hasPermission(user, BRAND_MANAGE, RequiredScope.ikalCompany(brand.getIkalCompanyId()))) {
            return;
        }
        permissionService.require(user, BRAND_MANAGE, RequiredScope.brand(brand.getId()));
    }

    private static void requireCompanyMembership(Brand brand, CurrentUser user) {
        if (!brand.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Brand not found");
        }
    }

    private static void requireUser(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
    }

    private void audit(Brand brand, CurrentUser user, String action) {
        auditService.record(AuditCommand.of(
                brand.getIkalCompanyId(),
                brand.getLegalEntityId(),
                user.userId(),
                action,
                "BRAND",
                brand.getId()));
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record BrandAuditSnapshot(
            UUID legalEntityId,
            String nameEn,
            String nameAr,
            Object brandType,
            Object positioning,
            String descriptionEn,
            String descriptionAr,
            BrandStatus status) {

        private static BrandAuditSnapshot capture(Brand brand) {
            return new BrandAuditSnapshot(
                    brand.getLegalEntityId(),
                    brand.getNameEn(),
                    brand.getNameAr(),
                    brand.getBrandType(),
                    brand.getPositioning(),
                    brand.getDescriptionEn(),
                    brand.getDescriptionAr(),
                    brand.getStatus());
        }

        private Set<String> changedFields(Brand brand) {
            Set<String> fields = new TreeSet<>();
            addIfChanged(fields, "legalEntityId", legalEntityId, brand.getLegalEntityId());
            addIfChanged(fields, "nameEn", nameEn, brand.getNameEn());
            addIfChanged(fields, "nameAr", nameAr, brand.getNameAr());
            addIfChanged(fields, "brandType", brandType, brand.getBrandType());
            addIfChanged(fields, "positioning", positioning, brand.getPositioning());
            addIfChanged(fields, "descriptionEn", descriptionEn, brand.getDescriptionEn());
            addIfChanged(fields, "descriptionAr", descriptionAr, brand.getDescriptionAr());
            addIfChanged(fields, "status", status, brand.getStatus());
            return fields;
        }

        private static void addIfChanged(Set<String> fields, String field, Object before, Object after) {
            if (!Objects.equals(before, after)) {
                fields.add(field);
            }
        }
    }
}
