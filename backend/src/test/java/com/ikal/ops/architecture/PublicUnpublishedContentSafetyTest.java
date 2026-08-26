package com.ikal.ops.architecture;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Cross-module guard that anonymous reads never use management/unfiltered content lookups. */
@Tag("unit")
class PublicUnpublishedContentSafetyTest {

    private static final Path MAIN = Path.of("src", "main", "java", "com", "ikal", "ops");

    @Test
    void publicCmsPageRequiresPublishedPageAndActiveBlocks() throws Exception {
        String source = source("content/service/PublicPageQueryService.java");

        assertThat(source)
                .contains("findBySlugAndStatusAndDeletedAtIsNull(")
                .contains("PageStatus.PUBLISHED")
                .contains(".filter(PublicPageQueryService::isPublished)")
                .contains("findAllByPageIdAndStatusAndDeletedAtIsNullOrderBySortOrderAscBlockKeyAsc(")
                .contains("ContentBlockStatus.ACTIVE")
                .contains("block.getStatus() == ContentBlockStatus.ACTIVE")
                .contains("!block.isDeleted()")
                .doesNotContain("findBySlugAndDeletedAtIsNull(");
    }

    @Test
    void publicLegalDocumentsRequireLatestPublishedNonDeletedVersion() throws Exception {
        String source = source("content/service/PublicLegalDocumentQueryService.java");

        assertThat(source)
                .contains("findFirstByTypeAndStatusAndDeletedAtIsNullOrderByPublishedAtDesc(")
                .contains("LegalDocumentStatus.PUBLISHED")
                .contains("candidate.getPublishedAt() != null")
                .contains("!candidate.isDeleted()")
                .contains("listPublished(")
                .contains("findAllByStatusAndDeletedAtIsNullOrderByTypeAsc(");
    }

    @Test
    void publicRecruitmentRequiresPublishedNonDeletedJobs() throws Exception {
        String source = source("recruitment/service/PublicJobQueryService.java");

        assertThat(source)
                .contains("findAllByStatusAndDeletedAtIsNullOrderByPublishedAtDesc(")
                .contains("findByIdAndStatusAndDeletedAtIsNull(")
                .contains("JobPostStatus.PUBLISHED")
                .contains(".filter(job -> isPublished(job, clock))")
                .contains("job.isPubliclyOpen(clock.instant())");
        assertThat(source("recruitment/domain/JobPost.java"))
                .contains("status == JobPostStatus.PUBLISHED")
                .contains("publishedAt != null")
                .contains("!isDeleted()");
    }

    @Test
    void publicMenuRequiresActiveHierarchyAndNonDeletedBrand() throws Exception {
        String source = source("menu/service/DefaultMenuPublicQueryService.java");

        assertThat(source)
                .contains("brand.getStatus() == BrandStatus.ACTIVE && !brand.isDeleted()")
                .contains("MenuStatus.ACTIVE")
                .contains("MenuCategoryStatus.ACTIVE")
                .contains("MenuItemStatus.ACTIVE")
                .contains("PriceStatus.ACTIVE")
                .contains("ModifierGroupStatus.ACTIVE")
                .contains("findActiveAccessibleByModifierGroupIds");
    }

    private static String source(String relative) throws Exception {
        return Files.readString(MAIN.resolve(relative), StandardCharsets.UTF_8);
    }
}
