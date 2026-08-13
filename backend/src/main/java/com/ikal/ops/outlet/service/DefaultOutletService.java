package com.ikal.ops.outlet.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.dto.CreateOutletCommand;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSearchQuery;
import com.ikal.ops.outlet.dto.UpdateOutletCommand;
import com.ikal.ops.outlet.mapper.OutletMapper;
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
public class DefaultOutletService implements OutletService {

    private static final String OUTLET_READ = "outlet.read";
    private static final String OUTLET_MANAGE = "outlet.manage";

    private final OutletRepository outletRepository;
    private final BrandRepository brandRepository;
    private final LegalEntityRepository legalEntityRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final OutletMapper outletMapper;

    public DefaultOutletService(
            OutletRepository outletRepository,
            BrandRepository brandRepository,
            LegalEntityRepository legalEntityRepository,
            PermissionService permissionService,
            AuditService auditService,
            OutletMapper outletMapper) {
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.legalEntityRepository =
                Objects.requireNonNull(legalEntityRepository, "legalEntityRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.outletMapper = Objects.requireNonNull(outletMapper, "outletMapper is required");
    }

    @Override
    @Transactional
    public OutletResponse createOutlet(CreateOutletCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(command.ikalCompanyId(), "ikalCompanyId is required");
        UUID brandId = Objects.requireNonNull(command.brandId(), "brandId is required");
        permissionService.require(user, OUTLET_MANAGE, RequiredScope.ikalCompany(companyId));

        Brand brand = brandRepository.findAccessibleById(brandId)
                .filter(found -> found.belongsToIkalCompany(companyId))
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));

        Outlet outlet = new Outlet(
                companyId,
                brand.getId(),
                command.nameEn(),
                command.nameAr(),
                command.outletType());
        // Ensure an outlet can exist without legal entity data (null legalEntityId is valid).
        // Optional LE link only when provided.
        if (command.legalEntityId() != null) {
            outlet.linkLegalEntity(resolveLegalEntityForCompany(command.legalEntityId(), companyId).getId());
        }
        outlet.updateLocation(
                command.city(),
                command.addressEn(),
                command.addressAr(),
                command.latitude(),
                command.longitude());
        if (!outletRepository.existsByBrandIdAndDefaultOutletTrueAndDeletedAtIsNull(brand.getId())) {
            outlet.makeDefault();
        }

        Outlet saved = outletRepository.save(outlet);
        audit(saved, user, "outlet.created");
        return outletMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OutletResponse updateOutlet(UUID id, UpdateOutletCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        Outlet outlet = loadOutlet(id);
        requireCompanyMembership(outlet, user);
        requireManage(user, outlet);
        OutletAuditSnapshot before = OutletAuditSnapshot.capture(outlet);

        outlet.rename(command.nameEn(), command.nameAr());
        outlet.changeOutletType(command.outletType());
        if (command.clearLegalEntity()) {
            outlet.unlinkLegalEntity();
        } else if (command.legalEntityId() != null) {
            outlet.linkLegalEntity(
                    resolveLegalEntityForCompany(command.legalEntityId(), outlet.getIkalCompanyId()).getId());
        }
        outlet.updateLocation(
                command.city(),
                command.addressEn(),
                command.addressAr(),
                command.latitude(),
                command.longitude());
        if (command.status() != null) {
            if (outlet.isDefaultOutlet() && command.status() == OutletStatus.INACTIVE) {
                throw new IllegalStateException("The default outlet must remain active");
            }
            outlet.changeStatus(command.status(), command.statusReason());
        }

        Outlet saved = outletRepository.save(outlet);
        Set<String> changedFields = before.changedFields(saved);
        if (!changedFields.isEmpty()) {
            auditService.recordOutletUpdated(
                    saved.getIkalCompanyId(),
                    saved.getLegalEntityId(),
                    saved.getBrandId(),
                    saved.getId(),
                    user.userId(),
                    changedFields);
        }
        return outletMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public OutletResponse getOutlet(UUID id, CurrentUser user) {
        requireUser(user);
        Outlet outlet = loadOutlet(id);
        requireCompanyMembership(outlet, user);
        requireRead(user, outlet);
        return outletMapper.toResponse(outlet);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutletResponse> searchOutlets(OutletSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(query.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, OUTLET_READ, RequiredScope.ikalCompany(companyId));

        return outletMapper.toResponses(
                outletRepository.searchAccessible(
                        companyId,
                        query.brandId(),
                        query.outletType() == null ? null : query.outletType().name(),
                        query.status() == null ? null : query.status().name(),
                        optionalText(query.query())));
    }

    private LegalEntity resolveLegalEntityForCompany(UUID legalEntityId, UUID companyId) {
        return legalEntityRepository.findAccessibleById(legalEntityId)
                .filter(legalEntity -> legalEntity.belongsToIkalCompany(companyId))
                .orElseThrow(() -> new IllegalArgumentException("Legal entity not found"));
    }

    private Outlet loadOutlet(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return outletRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Outlet not found"));
    }

    private void requireRead(CurrentUser user, Outlet outlet) {
        if (permissionService.hasPermission(user, OUTLET_READ, RequiredScope.ikalCompany(outlet.getIkalCompanyId()))) {
            return;
        }
        if (permissionService.hasPermission(user, OUTLET_READ, RequiredScope.brand(outlet.getBrandId()))) {
            return;
        }
        permissionService.require(user, OUTLET_READ, RequiredScope.outlet(outlet.getId()));
    }

    private void requireManage(CurrentUser user, Outlet outlet) {
        if (permissionService.hasPermission(
                user, OUTLET_MANAGE, RequiredScope.ikalCompany(outlet.getIkalCompanyId()))) {
            return;
        }
        if (permissionService.hasPermission(user, OUTLET_MANAGE, RequiredScope.brand(outlet.getBrandId()))) {
            return;
        }
        permissionService.require(user, OUTLET_MANAGE, RequiredScope.outlet(outlet.getId()));
    }

    private static void requireCompanyMembership(Outlet outlet, CurrentUser user) {
        if (!outlet.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Outlet not found");
        }
    }

    private static void requireUser(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
    }

    private void audit(Outlet outlet, CurrentUser user, String action) {
        auditService.record(AuditCommand.of(
                outlet.getIkalCompanyId(),
                outlet.getLegalEntityId(),
                outlet.getBrandId(),
                user.userId(),
                action,
                "OUTLET",
                outlet.getId()));
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record OutletAuditSnapshot(
            UUID legalEntityId,
            String nameEn,
            String nameAr,
            Object outletType,
            String city,
            String addressEn,
            String addressAr,
            Object latitude,
            Object longitude,
            OutletStatus status) {

        private static OutletAuditSnapshot capture(Outlet outlet) {
            return new OutletAuditSnapshot(
                    outlet.getLegalEntityId(),
                    outlet.getNameEn(),
                    outlet.getNameAr(),
                    outlet.getOutletType(),
                    outlet.getCity(),
                    outlet.getAddressEn(),
                    outlet.getAddressAr(),
                    outlet.getLatitude(),
                    outlet.getLongitude(),
                    outlet.getStatus());
        }

        private Set<String> changedFields(Outlet outlet) {
            Set<String> fields = new TreeSet<>();
            addIfChanged(fields, "legalEntityId", legalEntityId, outlet.getLegalEntityId());
            addIfChanged(fields, "nameEn", nameEn, outlet.getNameEn());
            addIfChanged(fields, "nameAr", nameAr, outlet.getNameAr());
            addIfChanged(fields, "outletType", outletType, outlet.getOutletType());
            addIfChanged(fields, "city", city, outlet.getCity());
            addIfChanged(fields, "addressEn", addressEn, outlet.getAddressEn());
            addIfChanged(fields, "addressAr", addressAr, outlet.getAddressAr());
            addIfChanged(fields, "latitude", latitude, outlet.getLatitude());
            addIfChanged(fields, "longitude", longitude, outlet.getLongitude());
            addIfChanged(fields, "status", status, outlet.getStatus());
            return fields;
        }

        private static void addIfChanged(Set<String> fields, String field, Object before, Object after) {
            if (!Objects.equals(before, after)) {
                fields.add(field);
            }
        }
    }
}
