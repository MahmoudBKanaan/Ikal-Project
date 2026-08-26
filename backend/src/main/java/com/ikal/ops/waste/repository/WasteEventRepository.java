package com.ikal.ops.waste.repository;
import com.ikal.ops.waste.domain.WasteEvent;
import java.util.*;
import org.springframework.data.jpa.repository.JpaRepository;
public interface WasteEventRepository extends JpaRepository<WasteEvent,UUID>{Optional<WasteEvent> findByIdAndIkalCompanyIdAndDeletedAtIsNull(UUID id,UUID companyId);List<WasteEvent> findAllByIkalCompanyIdAndDeletedAtIsNullOrderByOccurredAtDesc(UUID companyId);}
