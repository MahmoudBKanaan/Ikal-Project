package com.ikal.ops.content.repository;

import com.ikal.ops.content.domain.Page;
import com.ikal.ops.content.domain.PageStatus;
import com.ikal.ops.common.search.ArabicSearchNormalizer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PageRepository extends JpaRepository<Page, UUID> {
    Optional<Page> findByIdAndDeletedAtIsNull(UUID id);

    Optional<Page> findBySlugAndDeletedAtIsNull(String slug);

    Optional<Page> findBySlugAndStatusAndDeletedAtIsNull(String slug, PageStatus status);

    List<Page> findAllByStatusAndDeletedAtIsNullOrderBySlugAsc(PageStatus status);

    List<Page> findAllByDeletedAtIsNullOrderBySlugAsc();

    @Query("""
            select page from Page page
            where page.deletedAt is null
              and (cast(:normalizedQuery as string) is null
                   or page.normalizedSearchText like concat('%', cast(:normalizedQuery as string), '%'))
            order by page.slug asc
            """)
    List<Page> searchAccessibleNormalized(@Param("normalizedQuery") String normalizedQuery);

    default List<Page> searchAccessible(String query) {
        String normalizedQuery = query == null
                ? null
                : ArabicSearchNormalizer.normalizeForSearch(query);
        return searchAccessibleNormalized(normalizedQuery);
    }

    boolean existsBySlugAndDeletedAtIsNull(String slug);
}
