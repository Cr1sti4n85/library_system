package com.soracel.library_system.service;

import com.soracel.library_system.model.StripeEvent;
import com.soracel.library_system.payments.PaymentResult;

public interface StripeEventService {
    void registerEvent(PaymentResult result);
    StripeEvent getStripeEvent(String eventId);
}
