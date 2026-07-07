package com.ikal.ops.organization.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.organization.domain.Brand;
import com.ikal.ops.organization.domain.BrandStatus;
import com.ikal.ops.organization.dto.BrandResponse;
import com.ikal.ops.organization.dto.BrandSearchQuery;
import com.ikal.ops.organization.dto.CreateBrandCommand;
import com.ikal.ops.organization.dto.UpdateBrandCommand;
import com.ikal.ops.organization.mapper.BrandMapper;
import com.ikal.ops.organization.repository.BrandRepository;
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
public class DefaultBrandService implements BrandService {

    private static final String BRAND_READ = "brand.read";
    private static final String BRAND_MANAGE = "brand.manage";

    private final BrandRepository brandRepository;
    private final PermissionService permissionService;
    private final AuditService auditService;
    private final BrandMapper brandMapper;

    public DefaultBrandService(
            BrandRepository brandRepository,
            PermissionService permissionService,
            AuditService auditService,
            BrandMapper brandMapper) {
        this.brandRepository = Objects.requireNonNull(brandRepository, "brandRepository is required");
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

        brand.rename(command.nameEn(), command.nameAr());
        brand.changeBrandType(command.brandType());
        brand.changePositioning(command.positioning());
        brand.updateDescription(command.descriptionEn(), command.descriptionAr());
        if (command.status() == BrandStatus.ACTIVE) {
            brand.activate();
        } else if (command.status() == BrandStatus.INACTIVE) {
            brand.deactivate(command.statusReason());
        }

        Brand saved = brandRepository.save(brand);
        audit(saved, user, "brand.updated");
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

        return brandMapper.toResponses(
                brandRepository.searchAccessible(
                        companyId,
                        query.brandType(),
                        query.positioning(),
                        query.status(),
                        optionalText(query.query())));
    }

    private Brand loadBrand(UUID id) {
        Objects.requireNonNull(id, "id is required");
        return brandRepository.findAccessibleById(id)
                .orElseThrow(() -> new IllegalArgumentException("Brand not found"));
    }

    private void requireRead(CurrentUser user, Brand brand) {
        if (permissionService.hasPermission(user, BRAND_READ, RequiredScope.ikalCompany(brand.getIkalCompanyId()))) {
            return;
        }
        permissionService.require(user, BRAND_READ, RequiredScope.brand(brand.getId()));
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
                null,
                user.userId(),
                action,
                "BRAND",
                brand.getId()));
    }

    private static String optionalText(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
