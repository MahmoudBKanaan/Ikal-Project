package com.ikal.ops.payment.service;

import com.ikal.ops.payment.command.CreatePaymentIntentCommand;
import com.ikal.ops.payment.dto.PaymentIntentResult;
import com.ikal.ops.security.CurrentUser;

public interface PaymentIntentService {
    PaymentIntentResult createPaymentIntent(
            CreatePaymentIntentCommand command, CurrentUser user);
}
