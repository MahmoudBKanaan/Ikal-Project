package com.ikal.ops.purchasing.service;

import static com.ikal.ops.purchasing.dto.PurchasingDtos.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.ikal.ops.audit.*;
import com.ikal.ops.inventory.domain.*;
import com.ikal.ops.inventory.repository.*;
import com.ikal.ops.legalentity.repository.LegalEntityRepository;
import com.ikal.ops.purchasing.domain.*;
import com.ikal.ops.purchasing.repository.*;
import com.ikal.ops.security.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class PurchasingServiceTest {
    @Test void partialThenFullGoodsReceiptsAppendInventoryMovementsAndCompleteOrder(){
        UUID company=UUID.randomUUID(),orderId=UUID.randomUUID(),lineId=UUID.randomUUID(),supplierId=UUID.randomUUID(),legalEntityId=UUID.randomUUID(),locationId=UUID.randomUUID(),itemId=UUID.randomUUID(),actorId=UUID.randomUUID();
        CurrentUser user=new CurrentUser(actorId,company,"buyer",Set.of("purchasing.manage"),Set.of());
        SupplierRepository suppliers=mock(SupplierRepository.class);PurchaseOrderRepository orders=mock(PurchaseOrderRepository.class);PurchaseOrderLineRepository orderLines=mock(PurchaseOrderLineRepository.class);GoodsReceiptRepository receipts=mock(GoodsReceiptRepository.class);GoodsReceiptLineRepository receiptLines=mock(GoodsReceiptLineRepository.class);PurchasingCommandReceiptRepository commands=mock(PurchasingCommandReceiptRepository.class);LegalEntityRepository legalEntities=mock(LegalEntityRepository.class);InventoryItemRepository items=mock(InventoryItemRepository.class);StorageLocationRepository locations=mock(StorageLocationRepository.class);InventoryLotRepository lots=mock(InventoryLotRepository.class);StockMovementRepository movements=mock(StockMovementRepository.class);PermissionService permissions=mock(PermissionService.class);AuditService audit=mock(AuditService.class);Clock clock=Clock.fixed(Instant.parse("2026-08-21T10:00:00Z"),ZoneOffset.UTC);
        Supplier supplier=new Supplier(company,legalEntityId,"SUP-1","Supplier","المورد",null,null,null,null);ReflectionTestUtils.setField(supplier,"id",supplierId);
        PurchaseOrder order=new PurchaseOrder(company,legalEntityId,supplierId,"PO-1","SAR",LocalDate.of(2026,8,21),null,null);ReflectionTestUtils.setField(order,"id",orderId);order.submit(UUID.randomUUID(),clock.instant());order.approve(UUID.randomUUID(),clock.instant());
        PurchaseOrderLine line=new PurchaseOrderLine(company,orderId,itemId,1,new BigDecimal("4.0000"),new BigDecimal("10.0000"),new BigDecimal("15.0000"));ReflectionTestUtils.setField(line,"id",lineId);
        StorageLocation location=new StorageLocation(company,UUID.randomUUID(),null,"STORE-1","Store","مخزن",StorageLocationType.OUTLET_STORE);ReflectionTestUtils.setField(location,"id",locationId);
        when(orders.findByIdAndIkalCompanyIdAndDeletedAtIsNull(orderId,company)).thenReturn(Optional.of(order));when(locations.findByIdAndIkalCompanyIdAndDeletedAtIsNull(locationId,company)).thenReturn(Optional.of(location));when(suppliers.findByIdAndIkalCompanyIdAndDeletedAtIsNull(supplierId,company)).thenReturn(Optional.of(supplier));when(orderLines.findByIdAndPurchaseOrderIdAndIkalCompanyIdAndDeletedAtIsNull(lineId,orderId,company)).thenReturn(Optional.of(line));when(orderLines.findAllByPurchaseOrderIdAndIkalCompanyIdAndDeletedAtIsNullOrderByLineNumber(orderId,company)).thenReturn(List.of(line));when(commands.find(eq(company),anyString())).thenReturn(Optional.empty());when(permissions.hasPermission(eq(user),eq("purchasing.manage"),any())).thenReturn(true);
        List<GoodsReceiptLine> savedLines=new ArrayList<>();when(receipts.save(any())).thenAnswer(invocation->{GoodsReceipt value=invocation.getArgument(0);ReflectionTestUtils.setField(value,"id",UUID.randomUUID());return value;});when(receiptLines.save(any())).thenAnswer(invocation->{GoodsReceiptLine value=invocation.getArgument(0);ReflectionTestUtils.setField(value,"id",UUID.randomUUID());savedLines.add(value);return value;});when(receiptLines.findAllByGoodsReceiptIdAndIkalCompanyIdAndDeletedAtIsNullOrderById(any(),eq(company))).thenAnswer(invocation->savedLines);
        PurchasingService service=new PurchasingService(suppliers,orders,orderLines,receipts,receiptLines,commands,legalEntities,items,locations,lots,movements,permissions,audit,clock);
        GoodsReceiptResponse partial=service.receive(orderId,new GoodsReceiptRequest(locationId,"GR-1",null,List.of(new GoodsReceiptLineRequest(lineId,new BigDecimal("1.5000"),null,null,null))),"receipt-key-0001",user);
        assertThat(partial.totalQuantity()).isEqualByComparingTo("1.5000");assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);assertThat(line.getReceivedQuantity()).isEqualByComparingTo("1.5000");
        GoodsReceiptResponse complete=service.receive(orderId,new GoodsReceiptRequest(locationId,"GR-2",null,List.of(new GoodsReceiptLineRequest(lineId,new BigDecimal("2.5000"),null,null,null))),"receipt-key-0002",user);
        assertThat(complete.totalQuantity()).isEqualByComparingTo("2.5000");assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);assertThat(line.getReceivedQuantity()).isEqualByComparingTo("4.0000");
        var movement=org.mockito.ArgumentCaptor.forClass(StockMovement.class);verify(movements,times(2)).save(movement.capture());assertThat(movement.getAllValues()).extracting(StockMovement::getQuantityDelta).containsExactly(new BigDecimal("1.5000"),new BigDecimal("2.5000"));assertThat(movement.getAllValues()).allSatisfy(value->assertThat(value.getType()).isEqualTo(StockMovementType.RECEIPT));assertThat(movement.getAllValues().get(0).getSourceId()).isEqualTo(partial.id());assertThat(movement.getAllValues().get(1).getSourceId()).isEqualTo(complete.id());
    }
}
