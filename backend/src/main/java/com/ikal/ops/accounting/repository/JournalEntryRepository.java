package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.JournalEntry;
import com.ikal.ops.accounting.domain.JournalStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, UUID> {
    Optional<JournalEntry> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id, UUID company);
    List<JournalEntry> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByEntryDateDescEntryNumberDesc(UUID company);
    boolean existsByLegalEntityIdAndEntryNumberAndDeletedAtIsNull(UUID legal, String number);
    boolean existsByPeriodIdAndStatus(UUID period, JournalStatus status);
    Optional<JournalEntry> findByIkalCompanyIdAndSourceTypeAndSourceIdAndDeletedAtIsNull(UUID company, String sourceType, UUID sourceId);
}
