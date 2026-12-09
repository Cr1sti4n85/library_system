package com.soracel.library_system.repository;

import com.soracel.library_system.domain.SubscriptionStatus;
import com.soracel.library_system.model.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    @Query(
            """
    SELECT s FROM Subscription s
    WHERE s.user.id = :userId
    ORDER BY s.createdAt DESC
    LIMIT 1
    """
    )
    Optional<Subscription> findByUserId(@Param("userId") Long userId);

    @Query(
            """
    SELECT s FROM Subscription s
    WHERE s.isActive = true
    AND s.endDate < :today
    """
    )
    List<Subscription> findExpiredActiveSubscriptions(
            @Param("today") LocalDate today
    );

    Optional<Subscription> findByIdAndStatus(Long id, SubscriptionStatus status);

    Optional<Subscription> findByCustomerIdAndStatus(String customerId, SubscriptionStatus status);

    Optional<Subscription> findByUserIdAndPlanIdAndStatus(Long userId, Long planId, SubscriptionStatus status);

    Optional<Subscription> findBySubscriptionId(String subscriptionId);

    Optional<Subscription> findByUserIdAndIsActive(Long userId, boolean isActive);
}
