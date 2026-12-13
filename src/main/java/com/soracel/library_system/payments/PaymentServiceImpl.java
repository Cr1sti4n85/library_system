package com.soracel.library_system.payments;

import com.soracel.library_system.domain.*;
import com.soracel.library_system.mapper.PaymentMapper;
import com.soracel.library_system.model.*;
import com.soracel.library_system.payload.dto.PaymentDTO;
import com.soracel.library_system.repository.PaymentRepository;
import com.soracel.library_system.service.StripeEventService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {
    private final PaymentRepository paymentRepository;
    private final PaymentGateway paymentGateway;
    private final StripeEventService eventService;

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

    @Override
    public void handleWebhookEvent(WebhookRequest request) {
        paymentGateway.parseWebhook(request).ifPresent(paymentResult -> {
            StripeEvent event = eventService
                                .getStripeEvent(paymentResult.getEventId());

            if (event != null) {
                throw new IllegalArgumentException("El evento ya se encuentra registrado");
            }

            List<StripeEvent> list = eventService.getEventsByIdempotencyKey(paymentResult.getIdempotencyKey());

            if (!list.isEmpty() && paymentResult.getCancellationDate() != null) {
                throw new IllegalArgumentException("Evento de cancelación ya registrado");
            }

            eventService.registerEvent(paymentResult);
        });
    }
}
