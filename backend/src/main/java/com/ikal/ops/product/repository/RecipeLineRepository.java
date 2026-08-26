package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.RecipeLine;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecipeLineRepository extends JpaRepository<RecipeLine, UUID> {

    @Query("""
            select line
            from RecipeLine line
            where line.recipeId = :recipeId
              and line.deletedAt is null
            order by line.id asc
            """)
    List<RecipeLine> findAccessibleByRecipeId(@Param("recipeId") UUID recipeId);
}
