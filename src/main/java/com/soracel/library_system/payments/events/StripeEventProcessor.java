package com.soracel.library_system.payments.events;

import com.soracel.library_system.common.formatter.DateTimeFormat;
import com.soracel.library_system.domain.*;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.model.Fine;
import com.soracel.library_system.model.StripeEvent;
import com.soracel.library_system.model.Subscription;
import com.soracel.library_system.model.User;
import com.soracel.library_system.payments.PaymentService;
import com.soracel.library_system.repository.FineRepository;
import com.soracel.library_system.repository.StripeEventRepository;
import com.soracel.library_system.repository.SubscriptionRepository;
import com.soracel.library_system.service.EmailService;
import com.soracel.library_system.service.SubscriptionService;
import com.soracel.library_system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StripeEventProcessor {
    private final StripeEventRepository eventRepository;
    private final FineRepository fineRepository;
    private final SubscriptionService subscriptionService;
    private final SubscriptionRepository  subscriptionRepository;
    private final PaymentService paymentService;
    private final UserService userService;
    private final EmailService emailService;
    private final DateTimeFormat  dateTimeFormatter;
    @Value("${customerPortal}")
    private String customerPortal;
    private static final List<Long> RETRY_DELAYS = List.of(120L, 600L);

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleFailedEvent(Long eventId, String message) {
        StripeEvent event = eventRepository.findById(eventId)
                            .orElseThrow(()-> new NotFoundException("Id de evento no encontrado"));

        if (event.getRetryCount() >= event.getMaxRetries()){
            event.setStatus(EventProcessingStatus.FAILED);
        } else {
            long delay = RETRY_DELAYS.get(event.getRetryCount());
            event.setRetryCount(event.getRetryCount()+1);
            event.setNextAttempt(LocalDateTime.now().plusSeconds(delay));
        }
        event.setErrorMessage(message);
    }

    @Transactional
    public void processEvent(String eventId) {
        StripeEvent event = eventRepository.findByStripeEventId(eventId)
                .orElseThrow(() -> new NotFoundException("Evento no encontrado"));
        switch (event.getPaymentStatus()) {
            case COMPLETED -> {
                if (event.getFineId() != null) {
                    Fine fine = fineRepository.findById(event.getFineId())
                            .orElseThrow(() -> new NotFoundException("Multa no encontrada"));
                    fine.setPaidAt(event.getReceivedAt());
                    fine.setStatus(FineStatus.PAID);
                    fine.setPaymentIntentId(event.getPaymentIntentId());
                    fineRepository.save(fine);
                } else {
                    userService.updateUserCustomerId(
                            event.getUserId(),
                            event.getCustomerId());

                    subscriptionService.activateSubscription(
                                                                event.getSubscriptionId(),
                                                                event.getCustomerId(),
                                                                event.getStripeSubscriptionId());

                }

            }
            case SUBSCRIPTION_SUCCEEDED ->  {
                Subscription subscription = subscriptionService.findBySubscriptionId(event.getStripeSubscriptionId());
                User user = subscription.getUser();

                if (SubscriptionStatus.PAYMENT_FAILED == subscription.getStatus()){
                    subscription.setStatus(SubscriptionStatus.ACTIVE);
                    subscription.setIsActive(true);
                }
                subscription.setStartDate(event.getSubscriptionStart());
                subscription.setEndDate(event.getSubscriptionEnd());
                subscription = subscriptionRepository.save(subscription);

                paymentService.createPayment(
                        user,
                        subscription,
                        null,
                        PaymentType.SUBSCRIPTION,
                        PaymentProvider.STRIPE,
                        event.getInvoiceId(),
                        null,
                        subscription.getPrice(),
                        event.getPaymentStatus(),
                        event.getPaidAt());

                String paidAt = dateTimeFormatter.formatDateTimeForUser(event.getPaidAt(),
                        user.getTimeZone());

                emailService.registerEmailData(user.getEmail(), EmailType.SUBSCRIPTION_SUCCEEDED,
                        Map.of(
                        "userName", user.getFullName(),
                        "subscriptionName", subscription.getPlanName(),
                        "amount", subscription.getPrice(),
                        "paidAt", paidAt,
                        "subscriptionId", event.getStripeSubscriptionId(),
                        "invoiceId", event.getInvoiceId(),
                        "status", "Pagado"
                ));
            }
            case SUBSCRIPTION_FAILED -> {
                Subscription subscription = subscriptionService.findBySubscriptionId(event.getStripeSubscriptionId());
                User user = subscription.getUser();
                subscription.setStatus(SubscriptionStatus.PAYMENT_FAILED);
                subscription.setIsActive(false);
                Subscription updatedSub = subscriptionRepository.save(subscription);

                paymentService.createPayment(
                        user,
                        updatedSub,
                        null,
                        PaymentType.SUBSCRIPTION,
                        PaymentProvider.STRIPE,
                        event.getInvoiceId(),
                        null,
                        updatedSub.getPrice(),
                        event.getPaymentStatus(),
                        event.getPaidAt()
                    );

                String intent = dateTimeFormatter.formatDateTimeForUser(event.getPaidAt(),
                                                                        user.getTimeZone());

                emailService.registerEmailData(user.getEmail(), EmailType.PAYMENT_FAILED,
                        Map.of(
                                "userName", user.getFullName(),
                                "subscriptionName", subscription.getPlanName(),
                                "amount", subscription.getPrice(),
                                "subscriptionId", event.getStripeSubscriptionId(),
                                "customerPortal", customerPortal,
                                "paymentIntentDate", intent
                        ));

            }

            case SUCCEEDED ->   {
                    Fine fine = fineRepository.findById(event.getFineId())
                            .orElseThrow(() -> new NotFoundException("Multa no encontrada"));

                    paymentService.createPayment(
                            fine.getUser(),
                            null,
                            fine,
                            PaymentType.FINE,
                            PaymentProvider.STRIPE,
                            null,
                            event.getPaymentIntentId(),
                            fine.getAmount(),
                            event.getPaymentStatus(),
                            event.getPaidAt());

                    String paidAt = dateTimeFormatter.formatDateTimeForUser(event.getPaidAt(),
                                                                            fine.getUser().getTimeZone());

                    emailService.registerEmailData(fine.getUser().getEmail(), EmailType.FINE_SUCCEEDED,
                            Map.of(
                                    "userName", fine.getUser().getFullName(),
                                    "amount", fine.getAmount(),
                                    "paidAt", paidAt,
                                    "paymentIntentId", event.getPaymentIntentId(),
                                    "status", "Pagado",
                                    "reason", fine.getFineReason()
                            ));

            }
            case FAILED ->  {
                    Fine fine = fineRepository.findById(event.getFineId())
                            .orElseThrow(() -> new NotFoundException("Multa no encontrada"));

                    paymentService.createPayment(
                            fine.getUser(),
                            null,
                            fine,
                            PaymentType.FINE,
                            PaymentProvider.STRIPE,
                            null,
                            event.getPaymentIntentId(),
                            fine.getAmount(),
                            PaymentStatus.FAILED,
                            event.getPaidAt()
                    );

            }
            case SUBSCRIPTION_UPDATED -> {
                Subscription subscription = subscriptionService.findBySubscriptionId(event.getStripeSubscriptionId());
                subscription.setCancelledAt(event.getCancelAt());
                User user = subscription.getUser();
                String cancelAt = dateTimeFormatter.formatDateTimeForUser(event.getCancelAt(), user.getTimeZone());
                emailService.registerEmailData(user.getEmail(), EmailType.SUBSCRIPTION_CANCELED,
                        Map.of(
                                "userName", user.getFullName(),
                                "planName", subscription.getPlanName(),
                                "subscriptionId", subscription.getSubscriptionId(),
                                "cancelAt", cancelAt
                        ));

            }
            default -> throw new IllegalArgumentException("Status no válido: " + event.getPaymentStatus());

        }
        event.setStatus(EventProcessingStatus.COMPLETED);
        event.setProcessedAt(LocalDateTime.now());
        eventRepository.save(event);
    }
}
