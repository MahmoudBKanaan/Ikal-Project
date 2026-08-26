package com.ikal.ops.customer.repository;

import com.ikal.ops.customer.domain.LocationRecordStatus;
import com.ikal.ops.customer.domain.SaudiCity;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SaudiCityRepository extends JpaRepository<SaudiCity, UUID> {
    Optional<SaudiCity> findByIdAndDeletedAtIsNull(UUID id);

    Optional<SaudiCity> findByOfficialCodeAndDeletedAtIsNull(String officialCode);

    @Query(
            value = """
                    select city from SaudiCity city
                    where city.deletedAt is null
                      and city.status = :status
                      and exists (
                        select neighborhood.id from SaudiNeighborhood neighborhood
                        where neighborhood.cityId = city.id
                          and neighborhood.deletedAt is null
                          and neighborhood.status = :status
                      )
                    order by
                      case when :arabic = true then city.nameAr else city.nameEn end,
                      city.officialCode
                    """,
            countQuery = """
                    select count(city) from SaudiCity city
                    where city.deletedAt is null
                      and city.status = :status
                      and exists (
                        select neighborhood.id from SaudiNeighborhood neighborhood
                        where neighborhood.cityId = city.id
                          and neighborhood.deletedAt is null
                          and neighborhood.status = :status
                      )
                    """)
    Page<SaudiCity> findActive(
            @Param("status") LocationRecordStatus status,
            @Param("arabic") boolean arabic,
            Pageable pageable);

    @Query(
            value = """
                    select city from SaudiCity city
                    where city.deletedAt is null
                      and city.status = :status
                      and exists (
                        select neighborhood.id from SaudiNeighborhood neighborhood
                        where neighborhood.cityId = city.id
                          and neighborhood.deletedAt is null
                          and neighborhood.status = :status
                      )
                      and city.normalizedSearchText like concat('%', :query, '%')
                    order by
                      case when :arabic = true then city.nameAr else city.nameEn end,
                      city.officialCode
                    """,
            countQuery = """
                    select count(city) from SaudiCity city
                    where city.deletedAt is null
                      and city.status = :status
                      and exists (
                        select neighborhood.id from SaudiNeighborhood neighborhood
                        where neighborhood.cityId = city.id
                          and neighborhood.deletedAt is null
                          and neighborhood.status = :status
                      )
                      and city.normalizedSearchText like concat('%', :query, '%')
                    """)
    Page<SaudiCity> searchActive(
            @Param("status") LocationRecordStatus status,
            @Param("query") String query,
            @Param("arabic") boolean arabic,
            Pageable pageable);
}
