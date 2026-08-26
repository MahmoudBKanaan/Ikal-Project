package com.ikal.ops.outlet.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.legalentity.domain.LegalEntity;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletHourException;
import com.ikal.ops.outlet.domain.OutletOperatingHour;
import com.ikal.ops.outlet.domain.OutletServiceArea;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.dto.CreateOutletCommand;
import com.ikal.ops.outlet.dto.OutletHoursResponse;
import com.ikal.ops.outlet.dto.OutletResponse;
import com.ikal.ops.outlet.dto.OutletSearchQuery;
import com.ikal.ops.outlet.dto.OutletServiceAreaResponse;
import com.ikal.ops.outlet.dto.OutletSummary;
import com.ikal.ops.outlet.dto.ReplaceOutletHoursRequest;
import com.ikal.ops.outlet.dto.UpdateOutletCommand;
import com.ikal.ops.outlet.dto.UpsertOutletServiceAreaRequest;
import com.ikal.ops.outlet.mapper.OutletMapper;
import com.ikal.ops.outlet.repository.OutletHourExceptionRepository;
import com.ikal.ops.outlet.repository.OutletOperatingHourRepository;
import com.ikal.ops.outlet.repository.OutletRepository;
import com.ikal.ops.outlet.repository.OutletServiceAreaRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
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
    private final OutletOperatingHourRepository hourRepository;
    private final OutletHourExceptionRepository exceptionRepository;
    private final OutletServiceAreaRepository serviceAreaRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final OutletMapper outletMapper;

    public DefaultOutletService(
            OutletRepository outletRepository,
            BrandRepository brandRepository,
            LegalEntityRepository legalEntityRepository,
            OutletOperatingHourRepository hourRepository,
            OutletHourExceptionRepository exceptionRepository,
            OutletServiceAreaRepository serviceAreaRepository,
            PermissionService permissionService,
            AuditService auditService,
            OutletMapper outletMapper) {
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.legalEntityRepository =
                Objects.requireNonNull(legalEntityRepository, "legalEntityRepository is required");
        this.hourRepository = Objects.requireNonNull(hourRepository, "hourRepository is required");
        this.exceptionRepository = Objects.requireNonNull(exceptionRepository, "exceptionRepository is required");
        this.serviceAreaRepository =
                Objects.requireNonNull(serviceAreaRepository, "serviceAreaRepository is required");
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
            outlet.linkLegalEntity(
                    resolveLegalEntityForCompany(command.legalEntityId(), companyId).getId());
        }
        applyLocation(outlet, command.city(), command.cityId(), command.neighborhoodId(),
                command.addressEn(), command.addressAr(), command.latitude(), command.longitude());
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
            outlet.linkLegalEntity(resolveLegalEntityForCompany(
                    command.legalEntityId(), outlet.getIkalCompanyId()).getId());
        }
        applyLocation(outlet, command.city(), command.cityId(), command.neighborhoodId(),
                command.addressEn(), command.addressAr(), command.latitude(), command.longitude());
        if (command.status() != null) {
            if (outlet.isDefaultOutlet() && command.status() == OutletStatus.INACTIVE) {
                throw new IllegalStateException("The default outlet must remain active");
            }
            outlet.changeStatus(command.status(), command.statusReason());
        }
        if (Boolean.TRUE.equals(command.defaultOutlet())) {
            promoteDefault(outlet);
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
    public List<OutletSummary> searchOutlets(OutletSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(query.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, OUTLET_READ, RequiredScope.ikalCompany(companyId));

        return outletRepository.searchAccessible(
                        companyId,
                        query.brandId(),
                        query.legalEntityId(),
                        query.outletType() == null ? null : query.outletType().name(),
                        query.status() == null ? null : query.status().name(),
                        optionalText(query.city()),
                        optionalText(query.query())).stream()
                .filter(outlet -> hasReadScope(user, outlet))
                .map(this::toSummary)
                .toList();
    }

    private OutletSummary toSummary(Outlet outlet) {
        Brand brand = brandRepository.findAccessibleById(outlet.getBrandId())
                .filter(found -> found.belongsToIkalCompany(outlet.getIkalCompanyId()))
                .orElseThrow(() -> new IllegalStateException("Outlet brand not found"));
        LegalEntity legalEntity = outlet.getLegalEntityId() == null
                ? null
                : legalEntityRepository.findAccessibleById(outlet.getLegalEntityId())
                        .filter(found -> found.belongsToIkalCompany(outlet.getIkalCompanyId()))
                        .orElseThrow(() -> new IllegalStateException("Outlet legal entity not found"));
        return OutletSummary.from(outlet, brand, legalEntity, toHours(outlet).weekly());
    }

    @Override
    @Transactional
    public OutletResponse activateOutlet(UUID id, CurrentUser user) {
        Outlet outlet = loadManagedOutlet(id, user);
        outlet.activate();
        Outlet saved = outletRepository.save(outlet);
        audit(saved, user, "outlet.activated");
        return outletMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public OutletResponse deactivateOutlet(UUID id, String reason, CurrentUser user) {
        Outlet outlet = loadManagedOutlet(id, user);
        if (outlet.isDefaultOutlet()) {
            throw new IllegalStateException("The default outlet must remain active");
        }
        outlet.deactivate(reason);
        Outlet saved = outletRepository.save(outlet);
        audit(saved, user, "outlet.deactivated");
        return outletMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public OutletHoursResponse getHours(UUID outletId, CurrentUser user) {
        Outlet outlet = loadReadableOutlet(outletId, user);
        return toHours(outlet);
    }

    @Override
    @Transactional
    public OutletHoursResponse replaceHours(UUID outletId, ReplaceOutletHoursRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Outlet outlet = loadManagedOutlet(outletId, user);
        for (ReplaceOutletHoursRequest.WeeklyHourRequest weekly : request.weekly()) {
            OutletOperatingHour hours = hourRepository
                    .findAccessibleByOutletIdAndDay(outlet.getId(), weekly.dayOfWeek())
                    .orElseGet(() -> new OutletOperatingHour(
                            outlet.getId(), weekly.dayOfWeek(), weekly.closed(), weekly.openTime(), weekly.closeTime()));
            hours.replace(weekly.dayOfWeek(), weekly.closed(), weekly.openTime(), weekly.closeTime());
            hours.markUpdated(user.userId());
            if (hours.getId() == null) {
                hours.markCreated(user.userId());
            }
            hourRepository.save(hours);
        }
        if (request.exceptions() != null) {
            for (ReplaceOutletHoursRequest.DatedExceptionRequest exception : request.exceptions()) {
                OutletHourException stored = exceptionRepository
                        .findAccessibleByOutletIdAndDate(outlet.getId(), exception.exceptionDate())
                        .orElseGet(() -> new OutletHourException(
                                outlet.getId(),
                                exception.exceptionDate(),
                                exception.closed(),
                                exception.openTime(),
                                exception.closeTime(),
                                exception.reason()));
                stored.replace(
                        exception.exceptionDate(),
                        exception.closed(),
                        exception.openTime(),
                        exception.closeTime(),
                        exception.reason());
                stored.markUpdated(user.userId());
                if (stored.getId() == null) {
                    stored.markCreated(user.userId());
                }
                exceptionRepository.save(stored);
            }
        }
        audit(outlet, user, "outlet.hours.replaced");
        return toHours(outlet);
    }

    @Override
    @Transactional(readOnly = true)
    public List<OutletServiceAreaResponse> listServiceAreas(UUID outletId, CurrentUser user) {
        Outlet outlet = loadReadableOutlet(outletId, user);
        return serviceAreaRepository.findAccessibleByOutletId(outlet.getId()).stream()
                .map(OutletServiceAreaResponse::from)
                .toList();
    }

    @Override
    @Transactional
    public OutletServiceAreaResponse createServiceArea(
            UUID outletId, UpsertOutletServiceAreaRequest request, CurrentUser user) {
        Outlet outlet = loadManagedOutlet(outletId, user);
        OutletServiceArea area = new OutletServiceArea(outlet.getId(), request.nameEn(), request.nameAr());
        applyServiceArea(area, request);
        area.markCreated(user.userId());
        OutletServiceArea saved = serviceAreaRepository.save(area);
        audit(outlet, user, "outlet.service_area.created");
        return OutletServiceAreaResponse.from(saved);
    }

    @Override
    @Transactional
    public OutletServiceAreaResponse updateServiceArea(
            UUID outletId, UUID areaId, UpsertOutletServiceAreaRequest request, CurrentUser user) {
        Outlet outlet = loadManagedOutlet(outletId, user);
        OutletServiceArea area = serviceAreaRepository
                .findAccessibleById(areaId)
                .filter(found -> found.getOutletId().equals(outlet.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Service area not found"));
        if (request.version() != null && !Objects.equals(area.getVersion(), request.version())) {
            throw new jakarta.persistence.OptimisticLockException("Service area version is stale");
        }
        area.rename(request.nameEn(), request.nameAr());
        applyServiceArea(area, request);
        area.markUpdated(user.userId());
        return OutletServiceAreaResponse.from(serviceAreaRepository.save(area));
    }

    @Override
    @Transactional
    public void deleteServiceArea(UUID outletId, UUID areaId, CurrentUser user) {
        Outlet outlet = loadManagedOutlet(outletId, user);
        OutletServiceArea area = serviceAreaRepository
                .findAccessibleById(areaId)
                .filter(found -> found.getOutletId().equals(outlet.getId()))
                .orElseThrow(() -> new IllegalArgumentException("Service area not found"));
        area.markDeleted(user.userId());
        serviceAreaRepository.save(area);
        audit(outlet, user, "outlet.service_area.deleted");
    }

    private void applyServiceArea(OutletServiceArea area, UpsertOutletServiceAreaRequest request) {
        area.updateCoverage(
                request.areaType(),
                request.city(),
                request.cityId(),
                request.neighborhoodId(),
                request.radiusKm(),
                request.centerLatitude(),
                request.centerLongitude(),
                request.geoJson(),
                request.pickupEnabled(),
                request.deliveryEnabled(),
                request.salesChannelId(),
                request.deliveryFee(),
                request.minimumOrderAmount());
        if (request.status() != null) {
            area.changeStatus(request.status());
        }
    }

    private OutletHoursResponse toHours(Outlet outlet) {
        return new OutletHoursResponse(
                outlet.getId(),
                hourRepository.findAccessibleByOutletId(outlet.getId()).stream()
                        .map(hours -> new OutletHoursResponse.WeeklyHour(
                                hours.getDayOfWeek(),
                                hours.isClosed(),
                                hours.getOpenTime(),
                                hours.getCloseTime(),
                                hours.getVersion()))
                        .toList(),
                exceptionRepository.findAccessibleByOutletId(outlet.getId()).stream()
                        .map(exception -> new OutletHoursResponse.DatedException(
                                exception.getExceptionDate(),
                                exception.isClosed(),
                                exception.getOpenTime(),
                                exception.getCloseTime(),
                                exception.getReason(),
                                exception.getVersion()))
                        .toList());
    }

    private void promoteDefault(Outlet outlet) {
        outletRepository
                .searchAccessible(outlet.getIkalCompanyId(), outlet.getBrandId(), null, null, "ACTIVE", null, null)
                .stream()
                .filter(Outlet::isDefaultOutlet)
                .filter(existing -> !existing.getId().equals(outlet.getId()))
                .forEach(existing -> {
                    existing.clearDefault();
                    outletRepository.save(existing);
                });
        outlet.makeDefault();
        if (outlet.getStatus() != OutletStatus.ACTIVE) {
            throw new IllegalStateException("The default outlet must remain active");
        }
    }

    private Outlet loadReadableOutlet(UUID id, CurrentUser user) {
        requireUser(user);
        Outlet outlet = loadOutlet(id);
        requireCompanyMembership(outlet, user);
        requireRead(user, outlet);
        return outlet;
    }

    private Outlet loadManagedOutlet(UUID id, CurrentUser user) {
        requireUser(user);
        Outlet outlet = loadOutlet(id);
        requireCompanyMembership(outlet, user);
        requireManage(user, outlet);
        return outlet;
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
        if (!hasReadScope(user, outlet)) {
            throw NotFoundOrAccessDeniedException.forResource("outlet");
        }
    }

    private static void applyLocation(
            Outlet outlet, String legacyCity, UUID cityId, UUID neighborhoodId,
            String addressEn, String addressAr, java.math.BigDecimal latitude,
            java.math.BigDecimal longitude) {
        if (cityId != null) {
            outlet.updateCanonicalLocation(cityId, neighborhoodId, addressEn, addressAr, latitude, longitude);
        } else {
            outlet.updateLocation(legacyCity, addressEn, addressAr, latitude, longitude);
        }
    }

    private boolean hasReadScope(CurrentUser user, Outlet outlet) {
        return user.hasPermission(OUTLET_READ)
                && (hasExplicitCompanyScope(user, outlet.getIkalCompanyId())
                    || user.hasScope(com.ikal.ops.security.ScopeType.BRAND, outlet.getBrandId())
                    || user.hasScope(com.ikal.ops.security.ScopeType.OUTLET, outlet.getId()));
    }

    private static boolean hasExplicitCompanyScope(CurrentUser user, UUID companyId) {
        return user.isCeo() || user.scopes().stream()
                .anyMatch(scope -> scope.type() == com.ikal.ops.security.ScopeType.IKAL_COMPANY
                        && scope.resourceId().equals(companyId));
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
            throw NotFoundOrAccessDeniedException.forResource("outlet");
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
