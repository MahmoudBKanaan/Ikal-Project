package com.ikal.ops.menu.repository;

import com.ikal.ops.menu.domain.ComboChoice;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ComboChoiceRepository extends JpaRepository<ComboChoice, UUID> {
    @Query("""
            select choice from ComboChoice choice
            where choice.comboGroupId = :comboGroupId and choice.deletedAt is null
            order by choice.sortOrder asc, choice.id asc
            """)
    List<ComboChoice> findAccessibleByComboGroupId(@Param("comboGroupId") UUID comboGroupId);
}
