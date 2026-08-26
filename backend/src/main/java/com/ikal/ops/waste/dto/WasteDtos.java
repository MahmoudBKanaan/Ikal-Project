package com.ikal.ops.waste.dto;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.ikal.ops.waste.domain.*;
import jakarta.validation.constraints.*;
import java.math.*;
import java.time.*;
import java.util.*;
public final class WasteDtos {private WasteDtos(){}
 public record WasteEventRequest(@NotNull UUID locationId,@NotNull UUID itemId,UUID lotId,@NotNull @DecimalMin(value="0",inclusive=false) @Digits(integer=15,fraction=4) @JsonFormat(shape=JsonFormat.Shape.STRING) BigDecimal quantity,@NotBlank @Size(max=100) String reasonCode,@Size(max=2000) String reasonNotes,@NotNull @DecimalMin("0") @Digits(integer=15,fraction=4) @JsonFormat(shape=JsonFormat.Shape.STRING) BigDecimal unitCost,@NotBlank @Pattern(regexp="[A-Za-z]{3}") String currency,UUID evidenceFileId,@NotNull Instant occurredAt){}
 public record RejectWasteEventRequest(@NotBlank @Size(max=1000) String reason){}
 public record WasteEventResponse(UUID id,UUID locationId,UUID itemId,UUID lotId,@JsonFormat(shape=JsonFormat.Shape.STRING) BigDecimal quantity,String reasonCode,String reasonNotes,@JsonFormat(shape=JsonFormat.Shape.STRING) BigDecimal unitCost,@JsonFormat(shape=JsonFormat.Shape.STRING) BigDecimal totalCost,String currency,UUID evidenceFileId,Instant occurredAt,WasteEventStatus status,UUID approvedBy,Instant approvedAt,UUID rejectedBy,Instant rejectedAt,String rejectionReason,UUID stockMovementId,List<String> allowedActions){public static WasteEventResponse from(WasteEvent v){return new WasteEventResponse(v.getId(),v.getLocationId(),v.getItemId(),v.getLotId(),v.getQuantity(),v.getReasonCode(),v.getReasonNotes(),v.getUnitCost(),v.getTotalCost(),v.getCurrency(),v.getEvidenceFileId(),v.getOccurredAt(),v.getStatus(),v.getApprovedBy(),v.getApprovedAt(),v.getRejectedBy(),v.getRejectedAt(),v.getRejectionReason(),v.getStockMovementId(),v.getStatus()==WasteEventStatus.DRAFT?List.of("UPDATE","APPROVE","REJECT"):List.of());}}
}
