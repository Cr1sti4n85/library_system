package com.soracel.library_system.repository;

import com.soracel.library_system.model.EmailOutbox;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmailOutboxRepository extends JpaRepository<EmailOutbox, Long> {
}
