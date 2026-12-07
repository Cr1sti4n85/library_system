package com.soracel.library_system.common.notifications;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.model.EmailOutbox;
import com.soracel.library_system.repository.EmailOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailScheduler {

    private final EmailProcessor emailProcessor;
    private final EmailOutboxRepository emailOutboxRepository;

    @Scheduled(fixedDelay = 20000)
    public void processPendingNotifications() {
        Pageable pageable = PageRequest.of(0, 10);
        List<EmailOutbox> emails = emailOutboxRepository.findPendingEmails(EmailStatus.PENDING,
                LocalDateTime.now(), pageable);

        for (EmailOutbox email : emails) {
            try {
                emailProcessor.processEmail(email.getId());
            } catch (Exception ex) {
                log.error("Error al enviar email {}", email.getId(), ex);
                emailProcessor.handleFailure(email.getId(), ex.getMessage());
            }
        }
    }
}
