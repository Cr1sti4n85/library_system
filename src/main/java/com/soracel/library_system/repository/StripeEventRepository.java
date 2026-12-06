package com.soracel.library_system.repository;

import com.soracel.library_system.domain.EventProcessingStatus;
import com.soracel.library_system.model.StripeEvent;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StripeEventRepository extends JpaRepository<StripeEvent, Long> {


    @Query("""
    SELECT se FROM StripeEvent se
    WHERE se.status = "PENDING"
    OR se.status = "FAILED"
    ORDER BY se.paymentStatus ASC
    """)
    List<StripeEvent> findByStatusOrderByPaymentStatus(Pageable pageable);

    Optional<StripeEvent> findByStripeEventId(String stripeEventId);
}
