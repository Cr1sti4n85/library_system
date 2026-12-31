package com.soracel.library_system.repository;

import com.soracel.library_system.domain.FineStatus;
import com.soracel.library_system.domain.FineType;
import com.soracel.library_system.model.Fine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FineRepository extends JpaRepository<Fine, Long> {

    @Query("""
    SELECT f FROM Fine f
    WHERE (:userId IS NULL OR f.user.id = :userId)
    AND (:status IS NULL OR f.status = :status)
    AND (:type IS NULL OR f.fineType = :type)
    ORDER BY f.createdAt DESC
    """)
    Page<Fine> findAllWithFilters(
            @Param("userId") Long userId,
            @Param("status")FineStatus status,
            @Param("type")FineType type,
            Pageable pageable
            );

    Optional<Fine> findByPaymentIntentId(String paymentIntentId);

    List<Fine> findByUserId(Long id);

    @Query("""
    SELECT f FROM Fine f
    WHERE f.status = :status
    ORDER BY f.createdAt DESC
    """)
    Page<Fine> findByUserId(Long id, FineStatus status, Pageable pageable);
}
