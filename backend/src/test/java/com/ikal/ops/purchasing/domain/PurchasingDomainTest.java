package com.ikal.ops.purchasing.domain;

import static org.assertj.core.api.Assertions.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PurchasingDomainTest {
    @Test void lineAndOrderTotalsUseExactServerSideDecimalCalculations(){PurchaseOrder order=new PurchaseOrder(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"PO-1","sar",LocalDate.now(),null,null);PurchaseOrderLine line=new PurchaseOrderLine(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),1,new BigDecimal("3.0000"),new BigDecimal("10.1250"),new BigDecimal("15.0000"));order.setTotals(line.getSubtotal(),line.getTaxAmount());assertThat(line.getSubtotal()).isEqualByComparingTo("30.38");assertThat(line.getTaxAmount()).isEqualByComparingTo("4.56");assertThat(order.getGrandTotal()).isEqualByComparingTo("34.94");}
    @Test void purchaseOrderEnforcesSubmitApprovePartialAndCompleteStates(){UUID submitter=UUID.randomUUID(),approver=UUID.randomUUID();PurchaseOrder order=new PurchaseOrder(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"PO-2","SAR",LocalDate.now(),null,null);order.submit(submitter,Instant.now());order.approve(approver,Instant.now());order.updateReceiptState(false);assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.PARTIALLY_RECEIVED);order.updateReceiptState(true);assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);assertThatThrownBy(()->order.cancel(approver,Instant.now(),"late")).isInstanceOf(IllegalStateException.class);}
    @Test void receivedQuantityCannotExceedOrderedQuantity(){PurchaseOrderLine line=new PurchaseOrderLine(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),1,new BigDecimal("5.0000"),BigDecimal.ONE,new BigDecimal("15.0000"));line.receive(new BigDecimal("2.0000"));assertThat(line.isFullyReceived()).isFalse();assertThatThrownBy(()->line.receive(new BigDecimal("3.0001"))).isInstanceOf(IllegalStateException.class);line.receive(new BigDecimal("3.0000"));assertThat(line.isFullyReceived()).isTrue();}
    @Test void staleOrConflictingStateTransitionsFailClosed(){PurchaseOrder draft=new PurchaseOrder(UUID.randomUUID(),UUID.randomUUID(),UUID.randomUUID(),"PO-3","SAR",LocalDate.now(),null,null);assertThatThrownBy(()->draft.approve(UUID.randomUUID(),Instant.now())).isInstanceOf(IllegalStateException.class);draft.submit(UUID.randomUUID(),Instant.now());assertThatThrownBy(()->draft.submit(UUID.randomUUID(),Instant.now())).isInstanceOf(IllegalStateException.class);draft.approve(UUID.randomUUID(),Instant.now());draft.updateReceiptState(false);assertThatThrownBy(()->draft.cancel(UUID.randomUUID(),Instant.now(),"stale action")).isInstanceOf(IllegalStateException.class);}
}
