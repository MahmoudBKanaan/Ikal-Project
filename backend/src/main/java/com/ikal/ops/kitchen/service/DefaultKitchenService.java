package com.ikal.ops.kitchen.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.kitchen.domain.BrandKitchen;
import com.ikal.ops.kitchen.domain.Kitchen;
import com.ikal.ops.kitchen.domain.KitchenStatus;
import com.ikal.ops.kitchen.dto.BrandKitchenResponse;
import com.ikal.ops.kitchen.dto.CreateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.CreateKitchenCommand;
import com.ikal.ops.kitchen.dto.KitchenResponse;
import com.ikal.ops.kitchen.dto.KitchenSearchQuery;
import com.ikal.ops.kitchen.dto.UpdateBrandKitchenCommand;
import com.ikal.ops.kitchen.dto.UpdateKitchenCommand;
import com.ikal.ops.kitchen.mapper.KitchenMapper;
import com.ikal.ops.kitchen.repository.BrandKitchenRepository;
import com.ikal.ops.kitchen.repository.KitchenRepository;
import com.ikal.ops.outlet.domain.Outlet;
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
public class DefaultKitchenService implements KitchenService {

    private static final String KITCHEN_READ = "kitchen.read";
    private static final String KITCHEN_MANAGE = "kitchen.manage";

    private final KitchenRepository kitchenRepository;
    private final BrandKitchenRepository brandKitchenRepository;
    private final OutletRepository outletRepository;
    private final BrandRepository brandRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final KitchenMapper kitchenMapper;

    public DefaultKitchenService(
            KitchenRepository kitchenRepository,
            BrandKitchenRepository brandKitchenRepository,
            OutletRepository outletRepository,
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            KitchenMapper kitchenMapper) {
        this.kitchenRepository = Objects.requireNonNull(kitchenRepository, "kitchenRepository is required");
        this.brandKitchenRepository =
                Objects.requireNonNull(brandKitchenRepository, "brandKitchenRepository is required");
        this.outletRepository = Objects.requireNonNull(outletRepository, "outletRepository is required");
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
        this.permissionService = Objects.requireNonNull(permissionService, "permissionService is required");
        this.auditService = Objects.requireNonNull(auditService, "auditService is required");
        this.kitchenMapper = Objects.requireNonNull(kitchenMapper, "kitchenMapper is required");
    }

    @Override
    @Transactional
    public KitchenResponse createKitchen(CreateKitchenCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(command.ikalCompanyId(), "ikalCompanyId is required");
        UUID outletId = Objects.requireNonNull(command.outletId(), "outletId is required");
        permissionService.require(user, KITCHEN_MANAGE, RequiredScope.ikalCompany(companyId));

        Outlet outlet = outletRepository.findAccessibleById(outletId)
                .filter(found -> found.belongsToIkalCompany(companyId))
                .orElseThrow(() -> new IllegalArgumentException("Outlet not found"));

        Kitchen kitchen = new Kitchen(
                companyId,
                outlet.getId(),
                command.nameEn(),
                command.nameAr(),
                command.kitchenType());
        kitchen.changeCapacityLevel(command.capacityLevel());

        Kitchen saved = kitchenRepository.save(kitchen);
        auditKitchen(saved, user, "kitchen.created");
        return kitchenMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public KitchenResponse updateKitchen(UUID id, UpdateKitchenCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        Kitchen kitchen = loadKitchen(id);
        requireCompanyMembership(kitchen, user);
        requireManage(user, kitchen);
        KitchenAuditSnapshot before = KitchenAuditSnapshot.capture(kitchen);

        kitchen.rename(command.nameEn(), command.nameAr());
        kitchen.changeKitchenType(command.kitchenType());
        kitchen.changeCapacityLevel(command.capacityLevel());
        if (command.status() != null) {
            kitchen.changeStatus(command.status(), command.statusReason());
        }

        Kitchen saved = kitchenRepository.save(kitchen);
        Set<String> changedFields = before.changedFields(saved);
        if (!changedFields.isEmpty()) {
            auditService.recordKitchenUpdated(
                    saved.getIkalCompanyId(), saved.getId(), user.userId(), changedFields);
        }
        return kitchenMapper.toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public KitchenResponse getKitchen(UUID id, CurrentUser user) {
        requireUser(user);
        Kitchen kitchen = loadKitchen(id);
        requireCompanyMembership(kitchen, user);
        requireRead(user, kitchen);
        return kitchenMapper.toResponse(kitchen);
    }

    @Override
    @Transactional(readOnly = true)
    public List<KitchenResponse> searchKitchens(KitchenSearchQuery query, CurrentUser user) {
        Objects.requireNonNull(query, "query is required");
        requireUser(user);
        UUID companyId = Objects.requireNonNull(query.ikalCompanyId(), "ikalCompanyId is required");
        permissionService.require(user, KITCHEN_READ, RequiredScope.ikalCompany(companyId));

        return kitchenMapper.toResponses(
                kitchenRepository.searchAccessible(
                        companyId,
                        query.outletId(),
                        query.kitchenType() == null ? null : query.kitchenType().name(),
                        query.status() == null ? null : query.status().name(),
                        optionalText(query.query())));
    }

    @Override
    @Transactional
    public BrandKitchenResponse linkBrandToKitchen(CreateBrandKitchenCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        UUID brandId = Objects.requireNonNull(command.brandId(), "brandId is required");
        UUID kitchenId = Objects.requireNonNull(command.kitchenId(), "kitchenId is required");

        Kitchen kitchen = loadKitchen(kitchenId);
        requireCompanyMembership(kitchen, user);
        requireManage(user, kitchen);

        Brand brand = brandRepository.findAccessibleById(brandId)
                .filter(found -> found.belongsToIkalCompany(kitchen.getIkalCompanyId()))
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));

        brandKitchenRepository
                .findAccessibleByBrandIdAndKitchenId(brand.getId(), kitchen.getId())
                .ifPresent(existing -> {
                    throw new IllegalArgumentException("Brand kitchen link already exists");
                });

        BrandKitchen brandKitchen = new BrandKitchen(brand.getId(), kitchen.getId());
        BrandKitchen saved = brandKitchenRepository.save(brandKitchen);
        auditBrandKitchen(saved, kitchen.getIkalCompanyId(), user, "brand_kitchen.created");
        return kitchenMapper.toBrandKitchenResponse(saved);
    }

    @Override
    @Transactional
    public BrandKitchenResponse updateBrandKitchen(UUID id, UpdateBrandKitchenCommand command, CurrentUser user) {
        Objects.requireNonNull(command, "command is required");
        requireUser(user);
        BrandKitchen brandKitchen = brandKitchenRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand kitchen link not found"));
        Kitchen kitchen = loadKitchen(brandKitchen.getKitchenId());
        requireCompanyMembership(kitchen, user);
        requireManage(user, kitchen);

        brandKitchen.changeStatus(command.status(), command.statusReason());

        BrandKitchen saved = brandKitchenRepository.save(brandKitchen);
        auditBrandKitchen(saved, kitchen.getIkalCompanyId(), user, "brand_kitchen.updated");
        return kitchenMapper.toBrandKitchenResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BrandKitchenResponse> listBrandKitchens(UUID brandId, UUID kitchenId, CurrentUser user) {
        requireUser(user);
        if (kitchenId != null) {
            Kitchen kitchen = loadKitchen(kitchenId);
            requireCompanyMembership(kitchen, user);
            requireRead(user, kitchen);
        } else if (brandId != null) {
            Brand brand = brandRepository.findAccessibleById(brandId)
                    .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
            permissionService.require(user, KITCHEN_READ, RequiredScope.ikalCompany(brand.getIkalCompanyId()));
        } else {
            throw new IllegalArgumentException("brandId or kitchenId is required");
        }

        return kitchenMapper.toBrandKitchenResponses(
                brandKitchenRepository.searchAccessible(brandId, kitchenId, null));
    }

    private Kitchen loadKitchen(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return kitchenRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Kitchen not found"));
    }

    private void requireRead(CurrentUser user, Kitchen kitchen) {
        if (permissionService.hasPermission(
                user, KITCHEN_READ, RequiredScope.ikalCompany(kitchen.getIkalCompanyId()))) {
            return;
        }
        if (permissionService.hasPermission(user, KITCHEN_READ, RequiredScope.outlet(kitchen.getOutletId()))) {
            return;
        }
        permissionService.require(user, KITCHEN_READ, RequiredScope.kitchen(kitchen.getId()));
    }

    private void requireManage(CurrentUser user, Kitchen kitchen) {
        if (permissionService.hasPermission(
                user, KITCHEN_MANAGE, RequiredScope.ikalCompany(kitchen.getIkalCompanyId()))) {
            return;
        }
        if (permissionService.hasPermission(user, KITCHEN_MANAGE, RequiredScope.outlet(kitchen.getOutletId()))) {
            return;
        }
        permissionService.require(user, KITCHEN_MANAGE, RequiredScope.kitchen(kitchen.getId()));
    }

    private static void requireCompanyMembership(Kitchen kitchen, CurrentUser user) {
        if (!kitchen.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw new IllegalArgumentException("Kitchen not found");
        }
    }

    private static void requireUser(CurrentUser user) {
        Objects.requireNonNull(user, "user is required");
    }

    private void auditKitchen(Kitchen kitchen, CurrentUser user, String action) {
        auditService.record(AuditCommand.of(
                kitchen.getIkalCompanyId(),
                null,
                user.userId(),
                action,
                "KITCHEN",
                kitchen.getId()));
    }

    private void auditBrandKitchen(BrandKitchen brandKitchen, UUID companyId, CurrentUser user, String action) {
        auditService.record(AuditCommand.of(
                companyId,
                null,
                user.userId(),
                action,
                "BRAND_KITCHEN",
                brandKitchen.getId()));
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private record KitchenAuditSnapshot(
            String nameEn,
            String nameAr,
            Object kitchenType,
            Integer capacityLevel,
            KitchenStatus status) {

        private static KitchenAuditSnapshot capture(Kitchen kitchen) {
            return new KitchenAuditSnapshot(
                    kitchen.getNameEn(),
                    kitchen.getNameAr(),
                    kitchen.getKitchenType(),
                    kitchen.getCapacityLevel(),
                    kitchen.getStatus());
        }

        private Set<String> changedFields(Kitchen kitchen) {
            Set<String> fields = new TreeSet<>();
            addIfChanged(fields, "nameEn", nameEn, kitchen.getNameEn());
            addIfChanged(fields, "nameAr", nameAr, kitchen.getNameAr());
            addIfChanged(fields, "kitchenType", kitchenType, kitchen.getKitchenType());
            addIfChanged(fields, "capacityLevel", capacityLevel, kitchen.getCapacityLevel());
            addIfChanged(fields, "status", status, kitchen.getStatus());
            return fields;
        }

        private static void addIfChanged(Set<String> fields, String field, Object before, Object after) {
            if (!Objects.equals(before, after)) {
                fields.add(field);
            }
        }
    }
}
