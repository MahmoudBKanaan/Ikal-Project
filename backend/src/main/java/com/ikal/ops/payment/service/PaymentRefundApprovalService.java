package com.ikal.ops.payment.service;

import com.ikal.ops.payment.command.ApprovePaymentRefundCommand;
import com.ikal.ops.payment.dto.PaymentRefundApprovalResult;
import com.ikal.ops.security.CurrentUser;

public interface PaymentRefundApprovalService {
    PaymentRefundApprovalResult approveRefund(
            ApprovePaymentRefundCommand command, CurrentUser user);
}
