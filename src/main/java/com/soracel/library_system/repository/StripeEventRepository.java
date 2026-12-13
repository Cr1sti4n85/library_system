package com.soracel.library_system.repository;

import com.soracel.library_system.domain.EventProcessingStatus;
import com.soracel.library_system.model.StripeEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StripeEventRepository extends JpaRepository<StripeEvent, Long> {


    List<StripeEvent> findByStatusOrderByPaymentStatusAsc(EventProcessingStatus status ,Pageable pageable);

    Optional<StripeEvent> findByStripeEventId(String stripeEventId);

    Optional<List<StripeEvent>> findByIdempotencyKey(String idempotencyKey);
}
