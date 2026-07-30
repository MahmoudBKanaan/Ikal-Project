package com.ikal.ops.payment.service;

import com.ikal.ops.payment.command.RequestPaymentRefundCommand;
import com.ikal.ops.payment.dto.PaymentRefundRequestResult;
import com.ikal.ops.security.CurrentUser;

public interface PaymentRefundRequestService {
    PaymentRefundRequestResult requestRefund(
            RequestPaymentRefundCommand command, CurrentUser user);
}
