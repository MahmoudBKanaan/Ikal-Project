package com.ikal.ops.accounting.repository;

import com.ikal.ops.accounting.domain.JournalLine;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface JournalLineRepository extends JpaRepository<JournalLine, UUID> {
    List<JournalLine> findAllByJournalEntryIdAndIkalCompanyIdAndDeletedAtIsNullOrderByLineNumber(
            UUID journal, UUID company);
}
