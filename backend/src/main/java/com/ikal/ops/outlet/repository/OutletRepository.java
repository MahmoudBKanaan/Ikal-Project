package com.ikal.ops.outlet.repository;

import com.ikal.ops.outlet.domain.Outlet;
import com.ikal.ops.outlet.domain.OutletStatus;
import com.ikal.ops.outlet.domain.OutletType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OutletRepository extends JpaRepository<Outlet, UUID> {

    @Query("""
            select outlet
            from Outlet outlet
            where outlet.id = :id
              and outlet.deletedAt is null
            """)
    Optional<Outlet> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select outlet
            from Outlet outlet
            where outlet.ikalCompanyId = :ikalCompanyId
              and outlet.deletedAt is null
              and (:brandId is null or outlet.brandId = :brandId)
              and (:outletType is null or outlet.outletType = :outletType)
              and (:status is null or outlet.status = :status)
              and (cast(:query as string) is null
                   or lower(outlet.nameEn) like lower(concat('%', cast(:query as string), '%'))
                   or lower(outlet.nameAr) like lower(concat('%', cast(:query as string), '%'))
                   or lower(outlet.city) like lower(concat('%', cast(:query as string), '%')))
            order by outlet.nameEn asc
            """)
    List<Outlet> searchAccessible(
            @Param("ikalCompanyId") UUID ikalCompanyId,
            @Param("brandId") UUID brandId,
            @Param("outletType") OutletType outletType,
            @Param("status") OutletStatus status,
            @Param("query") String query);
}
