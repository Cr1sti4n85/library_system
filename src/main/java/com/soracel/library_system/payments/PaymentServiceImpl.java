package com.soracel.library_system.payments;

import com.soracel.library_system.domain.*;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.mapper.PaymentMapper;
import com.soracel.library_system.model.Fine;
import com.soracel.library_system.model.Payment;
import com.soracel.library_system.model.Subscription;
import com.soracel.library_system.model.User;
import com.soracel.library_system.payload.dto.PaymentDTO;
import com.soracel.library_system.repository.FineRepository;
import com.soracel.library_system.repository.PaymentRepository;
import com.soracel.library_system.repository.SubscriptionRepository;
import com.soracel.library_system.service.EmailService;
import com.soracel.library_system.service.SubscriptionService;
import com.soracel.library_system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

import static org.springframework.transaction.event.TransactionPhase.AFTER_COMMIT;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final UserService userService;
    private final SubscriptionService  subscriptionService;
    private final SubscriptionRepository  subscriptionRepository;
    private final FineRepository fineRepository;
    private final EmailService emailService;
    @Value("${customerPortal}")
    private String customerPortal;

    @Override
    public void createPayment(User user, Subscription subscription,
                              Fine fine, PaymentType paymentType,
                              PaymentProvider provider, String invoiceId,
                              String paymentIntentId, BigDecimal amount,
                              PaymentStatus status, LocalDateTime paidAt

    ) {

        Payment.PaymentBuilder builder = Payment.builder()
                .user(user)
                .paymentProvider(provider)
                .paymentType(paymentType)
                .status(status)
                .amount(amount)
                .paidAt(paidAt);

        if (subscription == null) {
            builder.fine(fine)
                    .paymentIntentId(paymentIntentId);
        } else {
            builder.subscription(subscription)
                    .invoiceId(invoiceId);
        }

        paymentRepository.save(builder.build());
    }


    @Override
    public Page<PaymentDTO> getAllPayments(Pageable pageable) {
        Page<Payment> payments = paymentRepository.findAll(pageable);
        return payments.map(PaymentMapper::toDTO);
    }

    @TransactionalEventListener(phase = AFTER_COMMIT)
    public void handleWebhookEvent(WebhookRequest request) {
        paymentGateway.parseWebhook(request).ifPresent(paymentResult -> {

            if (PaymentStatus.COMPLETED == paymentResult.getPaymentStatus()) {

                if (paymentResult.getMetadata().containsKey("fineId")){
                    //update fine
                    Fine fine = fineRepository.findById(paymentResult.getMetadata().get("fineId"))
                            .orElseThrow(() -> new NotFoundException("Multa no encontrada"));
                    fine.setPaidAt(LocalDateTime.now());
                    fine.setStatus(FineStatus.PAID);
                    fine.setPaymentIntentId(paymentResult.getPaymentIntentId());
                    fineRepository.save(fine);
                } else {
                    userService.updateUserCustomerId(
                            paymentResult.getMetadata().get("userId"),
                            paymentResult.getCustomerId());

                    subscriptionService.activateSubscription(paymentResult);
                }

            }

            if (PaymentStatus.SUCCEEDED ==  paymentResult.getPaymentStatus()) {
                if (paymentResult.getCustomerId() == null){
                    Fine fine = fineRepository.findById(paymentResult.getMetadata().get("fineId"))
                            .orElseThrow(() -> new NotFoundException("Multa no encontrada"));

                    createPayment(
                            fine.getUser(),
                            null,
                            fine,
                            PaymentType.FINE,
                            PaymentProvider.STRIPE,
                            null,
                            paymentResult.getPaymentIntentId(),
                            fine.getAmount(),
                            PaymentStatus.SUCCEEDED,
                            paymentResult.getPaidAt());

                    String recipient = fine.getUser().getEmail();
                    emailService.sendEmailWithTemplate(EmailType.FINE_SUCCEEDED,
                            recipient,
                            Map.of(
                                    "userName", fine.getUser().getFullName(),
                                    "amount", fine.getAmount(),
                                    "paidAt", paymentResult.getPaidAt(),
                                        "paymentIntentId", paymentResult.getPaymentIntentId(),
                                    "status", "Pagado",
                                    "reason", fine.getFineReason(),
                                    "year", LocalDateTime.now().getYear()
                            ));


                }

            } if (PaymentStatus.SUBSCRIPTION_SUCCEEDED ==  paymentResult.getPaymentStatus()) {
                User user = userService.getUserById(paymentResult.getMetadata().get("userId"));
                Subscription subscription = subscriptionRepository.findById(
                        paymentResult.getMetadata().get("subscriptionId"))
                        .orElseThrow(() -> new NotFoundException("Multa no encontrada"));

                if (SubscriptionStatus.PAYMENT_FAILED == subscription.getStatus()){
                    subscription.setStatus(SubscriptionStatus.ACTIVE);
                    subscription.setIsActive(true);
                }
                subscription.setStartDate(paymentResult.getSubscriptionDates().get("startDate"));
                subscription.setEndDate(paymentResult.getSubscriptionDates().get("endDate"));
                subscription = subscriptionRepository.save(subscription);

                createPayment(
                        user,
                        subscription,
                        null,
                        PaymentType.SUBSCRIPTION,
                        PaymentProvider.STRIPE,
                        paymentResult.getInvoiceId(),
                        null,
                        subscription.getPrice(),
                        PaymentStatus.SUBSCRIPTION_SUCCEEDED,
                        paymentResult.getPaidAt());

                String recipient = user.getEmail();
                emailService.sendEmailWithTemplate(EmailType.SUBSCRIPTION_SUCCEEDED,
                        recipient,
                        Map.of(
                                "userName", user.getFullName(),
                                "subscriptionName", subscription.getPlanName(),
                                "amount", subscription.getPrice(),
                                "paidAt", paymentResult.getPaidAt(),
                                "subscriptionId", paymentResult.getSubscriptionId(),
                                "invoiceId", paymentResult.getInvoiceId(),
                                "status", "Pagado",
                                "year", LocalDateTime.now().getYear()
                        ));

            }
            if (PaymentStatus.FAILED ==  paymentResult.getPaymentStatus()) {
                if (paymentResult.getCustomerId() == null){
                    Fine fine = fineRepository.findById(paymentResult.getMetadata().get("fineId"))
                            .orElseThrow(() -> new NotFoundException("Multa no encontrada"));

                    createPayment(
                            fine.getUser(),
                            null,
                            fine,
                            PaymentType.FINE,
                            PaymentProvider.STRIPE,
                            null,
                            paymentResult.getPaymentIntentId(),
                            fine.getAmount(),
                            PaymentStatus.FAILED,
                            paymentResult.getPaidAt()
                    );
                }
            }
            if (PaymentStatus.SUBSCRIPTION_FAILED ==  paymentResult.getPaymentStatus()) {
                User foundUser = userService.getUserById(paymentResult.getMetadata().get("userId"));
                Subscription subscription = subscriptionRepository.findById(
                                paymentResult.getMetadata().get("subscriptionId"))
                        .orElseThrow(() -> new NotFoundException("Multa no encontrada"));
                subscription.setStatus(SubscriptionStatus.PAYMENT_FAILED);
                subscription.setIsActive(false);
                Subscription updatedSub = subscriptionRepository.save(subscription);

                //CREATE FAILED SUBSCRIPTION PAYMENT
                createPayment(
                        foundUser,
                        updatedSub,
                        null,
                        PaymentType.SUBSCRIPTION,
                        PaymentProvider.STRIPE,
                        paymentResult.getInvoiceId(),
                        null,
                        updatedSub.getPrice(),
                        PaymentStatus.SUBSCRIPTION_FAILED,
                        paymentResult.getPaidAt()
                    );
                String recipient = foundUser.getEmail();

                emailService.sendEmailWithTemplate(EmailType.PAYMENT_FAILED, recipient,
                        Map.of("userName", foundUser.getFullName(),
                                "planName", subscription.getPlan().getPlanName(),
                                "amount", subscription.getPrice(),
                                "subscriptionId",  subscription.getSubscriptionId(),
                                "customerPortal", customerPortal,
                                "paymentIntentDate", paymentResult.getPaidAt(),
                                "year", LocalDateTime.now().getYear()));

            }
        });
    }
}
