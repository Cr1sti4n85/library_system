package com.soracel.library_system.repository;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.model.EmailOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {
    @Query("""
    SELECT e FROM EmailOutbox e
    WHERE e.status = :status
    AND e.nextAttemptAt <= :now
    ORDER BY e.nextAttemptAt ASC
""")
    List<EmailOutbox> findPendingEmails(@Param("status") EmailStatus status,
                                        @Param("now") LocalDateTime now,
                                        Pageable pageable);
}
