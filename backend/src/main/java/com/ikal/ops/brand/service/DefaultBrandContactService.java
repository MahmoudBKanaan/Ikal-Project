package com.ikal.ops.brand.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandContactProfile;
import com.ikal.ops.brand.dto.BrandContactResponse;
import com.ikal.ops.brand.dto.PublicBrandContactResponse;
import com.ikal.ops.brand.dto.UpsertBrandContactRequest;
import com.ikal.ops.brand.repository.BrandContactProfileRepository;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DefaultBrandContactService implements BrandContactService {

    private static final String BRAND_READ = "brand.read";
    private static final String BRAND_MANAGE = "brand.manage";

    private final BrandRepository brands;
    private final BrandContactProfileRepository contacts;
    private final PermissionService permissions;
    private final AuditService audits;

    public DefaultBrandContactService(
            BrandRepository brands,
            BrandContactProfileRepository contacts,
            PermissionService permissions,
            AuditService audits) {
        this.brands = Objects.requireNonNull(brands, "brands is required");
        this.contacts = Objects.requireNonNull(contacts, "contacts is required");
        this.permissions = Objects.requireNonNull(permissions, "permissions is required");
        this.audits = Objects.requireNonNull(audits, "audits is required");
    }

    @Override
    @Transactional(readOnly = true)
    public PublicBrandContactResponse getPublic(String brandCode) {
        Brand brand = brands.findPublicActiveByBrandCode(brandCode)
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        BrandContactProfile profile = contacts.findActiveByBrandId(brand.getId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand_contact"));
        return PublicBrandContactResponse.from(brand, profile);
    }

    @Override
    @Transactional(readOnly = true)
    public BrandContactResponse get(UUID brandId, CurrentUser user) {
        Brand brand = loadManagedBrand(brandId, user, BRAND_READ);
        return contacts.findActiveByBrandId(brand.getId())
                .map(profile -> BrandContactResponse.from(brand, profile))
                .orElseGet(() -> BrandContactResponse.empty(brand));
    }

    @Override
    @Transactional
    public BrandContactResponse upsert(UUID brandId, UpsertBrandContactRequest request, CurrentUser user) {
        Objects.requireNonNull(request, "request is required");
        Brand brand = loadManagedBrand(brandId, user, BRAND_MANAGE);
        BrandContactProfile profile = contacts.findActiveByBrandId(brand.getId()).orElse(null);
        boolean created = profile == null;
        if (created) {
            profile = new BrandContactProfile(
                    brand.getIkalCompanyId(),
                    brand.getId(),
                    request.phone(),
                    request.email(),
                    request.googleMapsUrl(),
                    request.instagramUrl(),
                    request.tiktokUrl(),
                    request.snapchatUrl(),
                    request.imageUrl(),
                    request.whatsappUrl(),
                    user.userId());
        } else {
            profile.replace(
                    request.phone(),
                    request.email(),
                    request.googleMapsUrl(),
                    request.instagramUrl(),
                    request.tiktokUrl(),
                    request.snapchatUrl(),
                    request.imageUrl(),
                    request.whatsappUrl());
            profile.markUpdated(user.userId());
        }
        BrandContactProfile saved = contacts.save(profile);
        audit(brand, user, created ? "brand.contact.created" : "brand.contact.updated", saved.getId());
        return BrandContactResponse.from(brand, saved);
    }

    private Brand loadManagedBrand(UUID brandId, CurrentUser user, String permission) {
        Objects.requireNonNull(user, "user is required");
        Brand brand = brands.findAccessibleById(Objects.requireNonNull(brandId, "brandId is required"))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        if (!brand.belongsToIkalCompany(user.ikalCompanyId()) && !user.isCeo()) {
            throw NotFoundOrAccessDeniedException.forResource("brand");
        }
        if (!permissions.hasPermission(user, permission, RequiredScope.ikalCompany(brand.getIkalCompanyId()))) {
            permissions.require(user, permission, RequiredScope.brand(brand.getId()));
        }
        return brand;
    }

    private void audit(Brand brand, CurrentUser user, String action, UUID contactId) {
        audits.record(AuditCommand.of(
                brand.getIkalCompanyId(),
                brand.getLegalEntityId(),
                brand.getId(),
                user.userId(),
                action,
                "BRAND_CONTACT",
                contactId));
    }
}
