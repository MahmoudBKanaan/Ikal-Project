package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.ProductAllergen;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductAllergenRepository extends JpaRepository<ProductAllergen, UUID> {

    @Query("""
            select assignment
            from ProductAllergen assignment
            where assignment.productId = :productId
              and assignment.deletedAt is null
            order by assignment.allergenId asc
            """)
    List<ProductAllergen> findAccessibleByProductId(@Param("productId") UUID productId);

    @Modifying
    @Query("""
            delete from ProductAllergen assignment
            where assignment.productId = :productId
            """)
    void deleteByProductId(@Param("productId") UUID productId);
}
