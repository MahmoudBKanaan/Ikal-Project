package com.ikal.ops.content.service;

import com.ikal.ops.audit.AuditCommand;
import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.exception.NotFoundOrAccessDeniedException;
import com.ikal.ops.content.domain.HeroImage;
import com.ikal.ops.content.repository.HeroImageRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import com.ikal.ops.security.RequiredScope;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HeroImageManagementService {
    private static final int MAXIMUM_IMAGES = 10;
    private static final long MAXIMUM_IMAGE_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final HeroImageRepository images;
    private final BrandRepository brands;
    private final FileAssetRepository files;
    private final PermissionService permissions;
    private final AuditService audits;
    private final Optional<PrivateObjectContentReader> contentReader;
    private final JdbcTemplate jdbc;

    public HeroImageManagementService(
            HeroImageRepository images,
            BrandRepository brands,
            FileAssetRepository files,
            PermissionService permissions,
            AuditService audits,
            Optional<PrivateObjectContentReader> contentReader,
            JdbcTemplate jdbc) {
        this.images = Objects.requireNonNull(images);
        this.brands = Objects.requireNonNull(brands);
        this.files = Objects.requireNonNull(files);
        this.permissions = Objects.requireNonNull(permissions);
        this.audits = Objects.requireNonNull(audits);
        this.contentReader = Objects.requireNonNull(contentReader);
        this.jdbc = Objects.requireNonNull(jdbc);
    }

    @Transactional(readOnly = true)
    public List<HeroImage> list(UUID brandId, CurrentUser user) {
        authorize(brandId, user);
        return List.copyOf(images.findAllByBrandIdAndDeletedAtIsNullOrderBySortOrderAsc(brandId));
    }

    @Transactional
    public HeroImage create(UUID brandId, UUID fileAssetId, String altTextEn, String altTextAr,
            CurrentUser user) {
        CurrentUser actor = authorize(brandId, user);
        permissions.require(actor, "file.manage", RequiredScope.ikalCompany(actor.ikalCompanyId()));
        ensureCarousel(brandId);
        List<HeroImage> current = images.lockActiveByBrandId(brandId);
        if (current.size() >= MAXIMUM_IMAGES) {
            throw new IllegalStateException("hero carousel already contains the maximum of 10 images");
        }
        FileAsset file = files.findAccessibleByIdAndIkalCompanyId(
                        Objects.requireNonNull(fileAssetId, "fileAssetId is required"), actor.ikalCompanyId())
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("file"));
        if (file.getPurpose() != FilePurpose.BANNER_IMAGE || !file.hasPassedVirusScan()
                || !IMAGE_TYPES.contains(file.getContentType())) {
            throw new IllegalArgumentException("hero image file must be a clean active banner image");
        }
        PrivateObjectContentReader reader = contentReader.orElseThrow(() ->
                new IllegalStateException("private object content reader is not configured"));
        byte[] content = reader.readPrivate(file.getStorageKey(), MAXIMUM_IMAGE_BYTES);
        HeroImageDimensions dimensions = HeroImageDimensions.inspect(content, file.getContentType());
        HeroImage saved = images.save(new HeroImage(brandId, file.getId(), altTextEn, altTextAr,
                current.size(), dimensions, actor.userId()));
        audit(actor, brandId, "content.hero_image.created", saved.getId());
        return saved;
    }

    @Transactional
    public void remove(UUID id, CurrentUser user) {
        HeroImage image = images.findByIdAndDeletedAtIsNull(Objects.requireNonNull(id, "id is required"))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("hero_image"));
        CurrentUser actor = authorize(image.getBrandId(), user);
        List<HeroImage> current = images.lockActiveByBrandId(image.getBrandId());
        if (current.size() <= 1) {
            throw new IllegalStateException("a hero carousel must retain at least one image");
        }
        image.markDeleted(actor.userId());
        images.save(image);
        normalizeOrder(current.stream().filter(value -> !value.getId().equals(id)).toList());
        audit(actor, image.getBrandId(), "content.hero_image.removed", image.getId());
    }

    @Transactional
    public List<HeroImage> reorder(UUID brandId, List<UUID> requestedIds, CurrentUser user) {
        CurrentUser actor = authorize(brandId, user);
        List<HeroImage> current = images.lockActiveByBrandId(brandId);
        List<UUID> ids = requestedIds == null ? List.of() : List.copyOf(requestedIds);
        if (ids.size() != current.size() || ids.size() < 1 || ids.size() > MAXIMUM_IMAGES
                || new HashSet<>(ids).size() != ids.size()) {
            throw new IllegalArgumentException("imageIds must contain every active hero image exactly once");
        }
        var byId = current.stream().collect(java.util.stream.Collectors.toMap(HeroImage::getId, value -> value));
        if (!byId.keySet().equals(new HashSet<>(ids))) {
            throw new IllegalArgumentException("imageIds must contain every active hero image exactly once");
        }
        List<HeroImage> ordered = new java.util.ArrayList<>();
        for (int index = 0; index < ids.size(); index++) {
            HeroImage image = byId.get(ids.get(index));
            image.changeSortOrder(index);
            ordered.add(image);
        }
        List<HeroImage> saved = images.saveAll(ordered);
        audit(actor, brandId, "content.hero_images.reordered", brandId);
        return List.copyOf(saved.stream().sorted(java.util.Comparator.comparingInt(HeroImage::getSortOrder)).toList());
    }

    private CurrentUser authorize(UUID brandId, CurrentUser user) {
        CurrentUser actor = Objects.requireNonNull(user, "user is required");
        Brand brand = brands.findAccessibleById(Objects.requireNonNull(brandId, "brandId is required"))
                .filter(value -> actor.ikalCompanyId().equals(value.getIkalCompanyId()))
                .orElseThrow(() -> NotFoundOrAccessDeniedException.forResource("brand"));
        permissions.require(actor, "content.manage", RequiredScope.brand(brand.getId()));
        return actor;
    }

    private void ensureCarousel(UUID brandId) {
        jdbc.update("""
                insert into hero_carousels (brand_id)
                values (?)
                on conflict (brand_id) do nothing
                """, brandId);
    }

    private void normalizeOrder(List<HeroImage> current) {
        for (int index = 0; index < current.size(); index++) current.get(index).changeSortOrder(index);
        images.saveAll(current);
    }

    private void audit(CurrentUser actor, UUID brandId, String action, UUID resourceId) {
        audits.record(AuditCommand.of(actor.ikalCompanyId(), null, brandId, actor.userId(),
                action, "HERO_IMAGE", resourceId));
    }
}
