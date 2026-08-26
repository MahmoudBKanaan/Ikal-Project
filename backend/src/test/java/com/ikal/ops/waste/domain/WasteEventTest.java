package com.ikal.ops.waste.domain;
import static org.assertj.core.api.Assertions.*;
import java.math.*;import java.time.*;import java.util.*;import org.junit.jupiter.api.Test;
class WasteEventTest {
 @Test void derivesExactCostSnapshot(){WasteEvent event=value();assertThat(event.getQuantity()).isEqualByComparingTo("2.5000");assertThat(event.getUnitCost()).isEqualByComparingTo("3.3333");assertThat(event.getTotalCost()).isEqualByComparingTo("8.33");}
 @Test void approvalAndRejectionAreTerminal(){WasteEvent approved=value();UUID movement=UUID.randomUUID();approved.approve(UUID.randomUUID(),Instant.now(),movement);assertThat(approved.getStatus()).isEqualTo(WasteEventStatus.APPROVED);assertThat(approved.getStockMovementId()).isEqualTo(movement);assertThatThrownBy(()->approved.reject(UUID.randomUUID(),Instant.now(),"invalid")).isInstanceOf(IllegalStateException.class);WasteEvent rejected=value();rejected.reject(UUID.randomUUID(),Instant.now(),"Insufficient evidence");assertThat(rejected.getStatus()).isEqualTo(WasteEventStatus.REJECTED);assertThat(rejected.getStockMovementId()).isNull();}
 private static WasteEvent value(){return new WasteEvent(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),null,new BigDecimal("2.5000"),"SPOILAGE","Temperature excursion",new BigDecimal("3.3333"),"SAR",null,Instant.parse("2026-08-21T09:00:00Z"));}
}
