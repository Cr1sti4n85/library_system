package com.soracel.library_system.repository;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.model.EmailOutbox;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {
    List<EmailOutbox> findByStatus(EmailStatus status, Pageable pageable);
}
