package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.ComboGroup;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComboGroupRepository extends JpaRepository<ComboGroup, UUID> {
    @Query("""
            select comboGroup from ComboGroup comboGroup
            where comboGroup.menuItemId = :menuItemId and comboGroup.deletedAt is null
            order by comboGroup.sortOrder asc, comboGroup.id asc
            """)
    List<ComboGroup> findAccessibleByMenuItemId(@Param("menuItemId") UUID menuItemId);
}
