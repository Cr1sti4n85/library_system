package com.soracel.library_system.service.impl;

import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.model.StripeEvent;
import com.soracel.library_system.payments.PaymentException;
import com.soracel.library_system.payments.PaymentResult;
import com.soracel.library_system.repository.StripeEventRepository;
import com.soracel.library_system.service.StripeEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class StripeEventServiceImpl implements StripeEventService {

    private final StripeEventRepository eventRepository;

    @Transactional
    public void registerEvent(PaymentResult result) {
        StripeEvent.StripeEventBuilder eventBuilder = StripeEvent.builder()
                .stripeEventId(result.getEventId())
                .receivedAt(LocalDateTime.now());

        switch (result.getPaymentStatus()) {
            case COMPLETED -> {
                if (result.getMetadata().containsKey("fineId")){
                    eventBuilder
                            .fineId(result.getMetadata().get("fineId"))
                            .paymentIntentId(result.getPaymentIntentId());
                } else {
                    eventBuilder
                            .customerId(result.getCustomerId())
                            .subscriptionId(result.getMetadata().get("subscriptionId"))
                            .stripeSubscriptionId(result.getSubscriptionId())
                            .userId(result.getMetadata().get("userId"));
                }
                eventBuilder.paymentStatus(result.getPaymentStatus());
                eventRepository.save(eventBuilder.build());

            }
            case SUCCEEDED, FAILED -> {
                if (result.getCustomerId() == null){
                    eventBuilder
                            .fineId(result.getMetadata().get("fineId"))
                            .paymentIntentId(result.getPaymentIntentId())
                            .paidAt(result.getPaidAt())
                            .paymentStatus(result.getPaymentStatus());

                    eventRepository.save(eventBuilder.build());

                }
            }

            case SUBSCRIPTION_SUCCEEDED -> {
                eventBuilder
                        .customerId(result.getCustomerId())
                        .stripeSubscriptionId(result.getSubscriptionId())
                        .subscriptionStart(result.getSubscriptionDates().get("startDate"))
                        .subscriptionEnd(result.getSubscriptionDates().get("endDate"))
                        .invoiceId(result.getInvoiceId())
                        .paidAt(result.getPaidAt())
                        .paymentStatus(result.getPaymentStatus());
                eventRepository.save(eventBuilder.build());

            }

            case SUBSCRIPTION_FAILED -> {
                eventBuilder
                        .stripeSubscriptionId(result.getSubscriptionId())
                        .invoiceId(result.getInvoiceId())
                        .paidAt(result.getPaidAt())
                        .paymentStatus(result.getPaymentStatus());
                eventRepository.save(eventBuilder.build());
            }

//     TODO case CANCELLED -> {}

            default -> {
                throw new PaymentException("Unknown payment status: "  + result.getPaymentStatus());
            }

        }

    }

    @Override
    public StripeEvent getStripeEvent(String eventId) {
        return eventRepository
                .findByStripeEventId(eventId).orElse(null);
    }


}
