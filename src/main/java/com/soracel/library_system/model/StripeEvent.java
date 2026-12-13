package com.soracel.library_system.model;

import com.soracel.library_system.domain.EventProcessingStatus;
import com.soracel.library_system.domain.PaymentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(name = "stripe_events")
public class StripeEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String stripeEventId;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private EventProcessingStatus status =  EventProcessingStatus.PENDING;

    @Enumerated(EnumType.STRING)
    private PaymentStatus paymentStatus;

    private Long fineId;

    private Long userId;

    private Long  subscriptionId;

    private String paymentIntentId;

    private String invoiceId;

    private String customerId;

    private String stripeSubscriptionId;

    private LocalDateTime subscriptionStart;

    private  LocalDateTime subscriptionEnd;

    private LocalDateTime paidAt;

    private LocalDateTime receivedAt;

    private LocalDateTime processedAt;

    private LocalDateTime cancelAt;

    private String idempotencyKey;

    @Builder.Default
    private Integer retryCount = 0;

    @Builder.Default
    private Integer maxRetries = 2;

    private LocalDateTime nextAttempt;

    private String errorMessage;
}
