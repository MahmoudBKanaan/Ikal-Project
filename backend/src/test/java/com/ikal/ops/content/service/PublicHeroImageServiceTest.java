package com.ikal.ops.content.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ikal.ops.brand.domain.Brand;
import com.ikal.ops.brand.domain.BrandType;
import com.ikal.ops.brand.repository.BrandRepository;
import com.ikal.ops.common.domain.BaseEntity;
import com.ikal.ops.content.domain.HeroImage;
import com.ikal.ops.content.repository.HeroImageRepository;
import com.ikal.ops.file.repository.FileAssetRepository;
import java.lang.reflect.Field;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Tag("unit")
@ExtendWith(MockitoExtension.class)
class PublicHeroImageServiceTest {
    @Mock BrandRepository brands;
    @Mock HeroImageRepository images;
    @Mock FileAssetRepository files;

    @Test
    void returnsOnlyTheFirstOrderedSlideForEachPhysicalSource() {
        UUID companyId = UUID.randomUUID();
        UUID brandId = UUID.randomUUID();
        UUID actorId = UUID.randomUUID();
        UUID repeatedFileId = UUID.randomUUID();
        Brand brand = withId(new Brand(companyId, "Luqma", "لقمة", "LUQMA",
                BrandType.RESTAURANT), brandId);
        HeroImage first = withId(new HeroImage(brandId, repeatedFileId, "First", "الأول", 0,
                new HeroImageDimensions(4970, 2297), actorId), UUID.randomUUID());
        HeroImage duplicate = withId(new HeroImage(brandId, repeatedFileId, "Duplicate", "مكرر", 1,
                new HeroImageDimensions(4970, 2297), actorId), UUID.randomUUID());
        HeroImage second = withId(new HeroImage(brandId, UUID.randomUUID(), "Second", "الثاني", 2,
                new HeroImageDimensions(4970, 2297), actorId), UUID.randomUUID());
        when(brands.findPublicActiveByBrandCode("LUQMA")).thenReturn(Optional.of(brand));
        when(images.findAllByBrandIdAndDeletedAtIsNullOrderBySortOrderAsc(brandId))
                .thenReturn(List.of(first, duplicate, second));
        PublicHeroImageService service = new PublicHeroImageService(brands, images, files,
                Optional.empty());

        var response = service.list("LUQMA", "en");

        assertThat(response).extracting(value -> value.altText())
                .containsExactly("First", "Second");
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
