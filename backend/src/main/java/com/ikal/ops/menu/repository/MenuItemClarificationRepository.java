package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.MenuItemClarification;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MenuItemClarificationRepository
        extends JpaRepository<MenuItemClarification, UUID> {

    @Query("""
            select clarification from MenuItemClarification clarification
            where clarification.id = :id and clarification.deletedAt is null
            """)
    Optional<MenuItemClarification> findAccessibleById(@Param("id") UUID id);

    @Query("""
            select clarification
            from MenuItemClarification clarification
            where (clarification.sourceMenuItemId = :menuItemId
                   or clarification.targetMenuItemId = :menuItemId)
              and clarification.deletedAt is null
            order by clarification.createdAt desc
            """)
    List<MenuItemClarification> findAccessibleByMenuItemId(
            @Param("menuItemId") UUID menuItemId);
}
