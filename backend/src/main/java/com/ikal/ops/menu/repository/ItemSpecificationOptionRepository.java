package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.ItemSpecificationOption;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemSpecificationOptionRepository
        extends JpaRepository<ItemSpecificationOption, UUID> {

    @Query("""
            select option from ItemSpecificationOption option
            where option.id = :id and option.deletedAt is null
            """)
    Optional<ItemSpecificationOption> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select option from ItemSpecificationOption option
            where option.specificationId in :specificationIds
              and option.deletedAt is null
            order by option.specificationId asc, option.sortOrder asc, option.nameEn asc
            """)
    List<ItemSpecificationOption> findAccessibleBySpecificationIds(
            @Param("specificationIds") Collection<UUID> specificationIds);

    @Query("""
            select option
            from ItemSpecificationOption option
            where option.specificationId = :specificationId
              and option.deletedAt is null
              and (cast(:query as string) is null
                   or lower(option.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(option.nameAr) like lower(concat('%', cast(:query as string), '%')))
            order by option.sortOrder asc, option.nameEn asc
            """)
    List<ItemSpecificationOption> searchAccessible(
            @Param("specificationId") UUID specificationId,
            @Param("query") String query);

    @Query("""
            select option
            from ItemSpecificationOption option
            where option.specificationId = :specificationId
              and option.defaultOption = true
              and option.deletedAt is null
            """)
    Optional<ItemSpecificationOption> findAccessibleDefault(
            @Param("specificationId") UUID specificationId);
}
