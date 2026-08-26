package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ikal.ops.audit.AuditService;
import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.content.domain.HeroImage;
import com.ikal.ops.content.repository.HeroImageRepository;
import com.ikal.ops.file.domain.FileAsset;
import com.ikal.ops.file.domain.FilePurpose;
import com.ikal.ops.file.integration.PrivateObjectContentReader;
import com.ikal.ops.file.repository.FileAssetRepository;
import com.ikal.ops.security.CurrentUser;
import com.ikal.ops.security.PermissionService;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class HeroImageManagementServiceTest {
    @Mock HeroImageRepository images;
    @Mock BrandRepository brands;
    @Mock FileAssetRepository files;
    @Mock PermissionService permissions;
    @Mock AuditService audits;
    @Mock JdbcTemplate jdbc;
    private UUID companyId;
    private UUID brandId;
    private UUID userId;
    private CurrentUser user;
    private HeroImageManagementService service;

    @BeforeEach
    void setUp() throws Exception {
        companyId = UUID.randomUUID();
        brandId = UUID.randomUUID();
        userId = UUID.randomUUID();
        user = new CurrentUser(userId, companyId, "content-manager",
                Set.of("content.manage", "file.manage"), Set.of());
        Brand brand = withId(new Brand(companyId, "Luqma", "لقمة", "LUQMA", BrandType.RESTAURANT), brandId);
        when(brands.findAccessibleById(brandId)).thenReturn(Optional.of(brand));
        byte[] currentHero = Files.readAllBytes(Path.of("catalog/luqma/heroes/01.webp"));
        PrivateObjectContentReader reader = (key, maximum) -> currentHero;
        service = new HeroImageManagementService(images, brands, files, permissions, audits,
                Optional.of(reader), jdbc);
    }

    @Test
    void createsOnlyFromACleanBannerFileAndUsesServerInspectedDimensions() {
        UUID fileId = UUID.randomUUID();
        FileAsset file = withId(new FileAsset(companyId, null, null, "hero.webp", "hero.webp",
                "files/00000000-0000-4000-8000-000000000001", "image/webp", 100,
                FilePurpose.BANNER_IMAGE, userId), fileId);
        file.markClean();
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, companyId)).thenReturn(Optional.of(file));
        when(images.lockActiveByBrandId(brandId)).thenReturn(List.of());
        when(images.save(any(HeroImage.class))).thenAnswer(invocation -> withId(invocation.getArgument(0), UUID.randomUUID()));

        HeroImage created = service.create(brandId, fileId, "Home offer", "عرض رئيسي", user);

        assertThat(created.getPixelWidth()).isEqualTo(4970);
        assertThat(created.getPixelHeight()).isEqualTo(2297);
        assertThat(created.getSortOrder()).isZero();
        verify(audits).record(any());
    }

    @Test
    void refusesAnEleventhImageAndRemovalOfTheLastImage() {
        HeroImage existing = withId(new HeroImage(brandId, UUID.randomUUID(), "Offer", "عرض", 0,
                new HeroImageDimensions(4970, 2297), userId), UUID.randomUUID());
        when(images.lockActiveByBrandId(brandId)).thenReturn(java.util.stream.IntStream.range(0, 10)
                .mapToObj(index -> existing).toList());
        assertThatThrownBy(() -> service.create(brandId, UUID.randomUUID(), "Offer", "عرض", user))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("maximum");

        when(images.findByIdAndDeletedAtIsNull(existing.getId())).thenReturn(Optional.of(existing));
        when(images.lockActiveByBrandId(brandId)).thenReturn(List.of(existing));
        assertThatThrownBy(() -> service.remove(existing.getId(), user))
                .isInstanceOf(IllegalStateException.class).hasMessageContaining("at least one");
    }

    @Test
    void refusesUnscannedOrWrongPurposeFilesAndAuthorizesTheExactBrand() {
        UUID fileId = UUID.randomUUID();
        FileAsset pending = withId(new FileAsset(companyId, null, null, "hero.webp", "hero.webp",
                "files/00000000-0000-4000-8000-000000000002", "image/webp", 100,
                FilePurpose.BANNER_IMAGE, userId), fileId);
        when(files.findAccessibleByIdAndIkalCompanyId(fileId, companyId)).thenReturn(Optional.of(pending));
        when(images.lockActiveByBrandId(brandId)).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(brandId, fileId, "Offer", "عرض", user))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("clean active banner");

        UUID otherBrand = UUID.randomUUID();
        when(brands.findAccessibleById(otherBrand)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.list(otherBrand, user))
                .isInstanceOf(com.ikal.ops.common.exception.NotFoundOrAccessDeniedException.class);
    }

    @Test
    void reordersOnlyTheExactBrandCarousel() {
        HeroImage first = withId(new HeroImage(brandId, UUID.randomUUID(), "One", "واحد", 0,
                new HeroImageDimensions(4970, 2297), userId), UUID.randomUUID());
        HeroImage second = withId(new HeroImage(brandId, UUID.randomUUID(), "Two", "اثنان", 1,
                new HeroImageDimensions(4970, 2297), userId), UUID.randomUUID());
        when(images.lockActiveByBrandId(brandId)).thenReturn(List.of(first, second));
        when(images.saveAll(org.mockito.ArgumentMatchers.anyList()))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<HeroImage> reordered = service.reorder(brandId, List.of(second.getId(), first.getId()), user);

        assertThat(reordered).extracting(HeroImage::getId).containsExactly(second.getId(), first.getId());
        assertThat(second.getSortOrder()).isZero();
        assertThat(first.getSortOrder()).isEqualTo(1);
    }

    private static <T extends BaseEntity> T withId(T value, UUID id) {
        try {
            Field field = BaseEntity.class.getDeclaredField("id");
            field.setAccessible(true);
            field.set(value, id);
            return value;
        } catch (ReflectiveOperationException exception) {
            throw new AssertionError(exception);
        }
    }
}
