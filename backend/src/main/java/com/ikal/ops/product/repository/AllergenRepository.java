package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.Allergen;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AllergenRepository extends JpaRepository<Allergen, UUID> {

    @Query("""
            select allergen
            from Allergen allergen
            where allergen.deletedAt is null
            order by allergen.code asc
            """)
    List<Allergen> searchAccessible();
}
