package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.LocationRecordStatus;
import com.ikal.ops.customer.domain.SaudiNeighborhood;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaudiNeighborhoodRepository extends JpaRepository<SaudiNeighborhood, UUID> {
    Optional<SaudiNeighborhood> findByIdAndDeletedAtIsNull(UUID id);

    Optional<SaudiNeighborhood> findByOfficialCodeAndDeletedAtIsNull(String officialCode);

    @Query(
            value = """
                    select neighborhood from SaudiNeighborhood neighborhood
                    where neighborhood.deletedAt is null
                      and neighborhood.status = :status
                      and neighborhood.cityId = :cityId
                    order by
                      case when :arabic = true then neighborhood.nameAr else neighborhood.nameEn end,
                      neighborhood.officialCode
                    """,
            countQuery = """
                    select count(neighborhood) from SaudiNeighborhood neighborhood
                    where neighborhood.deletedAt is null
                      and neighborhood.status = :status
                      and neighborhood.cityId = :cityId
                    """)
    Page<SaudiNeighborhood> findActiveByCity(
            @Param("cityId") UUID cityId,
            @Param("status") LocationRecordStatus status,
            @Param("arabic") boolean arabic,
            Pageable pageable);

    @Query(
            value = """
                    select neighborhood from SaudiNeighborhood neighborhood
                    where neighborhood.deletedAt is null
                      and neighborhood.status = :status
                      and neighborhood.cityId = :cityId
                      and neighborhood.normalizedSearchText like concat('%', :query, '%')
                    order by
                      case when :arabic = true then neighborhood.nameAr else neighborhood.nameEn end,
                      neighborhood.officialCode
                    """,
            countQuery = """
                    select count(neighborhood) from SaudiNeighborhood neighborhood
                    where neighborhood.deletedAt is null
                      and neighborhood.status = :status
                      and neighborhood.cityId = :cityId
                      and neighborhood.normalizedSearchText like concat('%', :query, '%')
                    """)
    Page<SaudiNeighborhood> searchActiveByCity(
            @Param("cityId") UUID cityId,
            @Param("status") LocationRecordStatus status,
            @Param("query") String query,
            @Param("arabic") boolean arabic,
            Pageable pageable);
}
