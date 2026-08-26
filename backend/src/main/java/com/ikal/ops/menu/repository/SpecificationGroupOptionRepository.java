package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.SpecificationGroupOption;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpecificationGroupOptionRepository extends JpaRepository<SpecificationGroupOption, UUID> {

    @Query("""
            select option
            from SpecificationGroupOption option
            where option.specificationGroupId in :groupIds
              and option.deletedAt is null
            order by option.specificationGroupId asc, option.sortOrder asc, option.nameEn asc
            """)
    List<SpecificationGroupOption> findAccessibleByGroupIds(
            @Param("groupIds") Collection<UUID> groupIds);

    @Query("""
            select option
            from SpecificationGroupOption option
            where option.id = :id
              and option.deletedAt is null
            """)
    Optional<SpecificationGroupOption> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select option
            from SpecificationGroupOption option
            where option.specificationGroupId = :groupId
              and option.deletedAt is null
            order by option.sortOrder asc, option.nameEn asc
            """)
    List<SpecificationGroupOption> findAccessibleByGroupId(@Param("groupId") UUID groupId);

    @Query("""
            select option
            from SpecificationGroupOption option
            where option.specificationGroupId = :groupId
              and option.defaultOption = true
              and option.deletedAt is null
            """)
    Optional<SpecificationGroupOption> findAccessibleDefault(@Param("groupId") UUID groupId);
}
