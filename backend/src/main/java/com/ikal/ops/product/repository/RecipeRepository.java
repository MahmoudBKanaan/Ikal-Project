package com.ikal.ops.product.repository;

import com.ikal.ops.product.domain.Recipe;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RecipeRepository extends JpaRepository<Recipe, UUID> {

    @Query("""
            select recipe
            from Recipe recipe
            where recipe.productId = :productId
              and recipe.deletedAt is null
            order by recipe.recipeVersion desc
            """)
    List<Recipe> findAccessibleByProductId(@Param("productId") UUID productId);

    @Query("""
            select max(recipe.recipeVersion)
            from Recipe recipe
            where recipe.productVariantId = :productVariantId
              and recipe.deletedAt is null
            """)
    Optional<Integer> findMaxVersion(@Param("productVariantId") UUID productVariantId);
}
