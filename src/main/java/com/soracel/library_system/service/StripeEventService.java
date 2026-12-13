package com.soracel.library_system.service;

import com.soracel.library_system.model.StripeEvent;
import com.soracel.library_system.payments.PaymentResult;

import java.util.List;

public interface StripeEventService {
    void registerEvent(PaymentResult result);
    StripeEvent getStripeEvent(String eventId);
    List<StripeEvent> getEventsByIdempotencyKey(String idempotencyKey);
}
