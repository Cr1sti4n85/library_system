package com.soracel.library_system.common.notifications;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.domain.EventProcessingStatus;
import com.soracel.library_system.model.EmailOutbox;
import com.soracel.library_system.model.StripeEvent;
import com.soracel.library_system.repository.EmailOutboxRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class EmailScheduler {

    private final EmailProcessor emailProcessor;
    private final EmailOutboxRepository emailOutboxRepository;

    @Scheduled(fixedDelay = 30000)
    public void processPendingEvents() {
        Pageable pageable = PageRequest.of(0, 10);
        List<EmailOutbox> emails = emailOutboxRepository.findByStatus(EmailStatus.PENDING, pageable);

        for (EmailOutbox email : emails) {
            if (email.getStatus() == (EmailStatus.PENDING) && email.getRetryCount() == 2) {
                email.setStatus(EmailStatus.FAILED);
                continue;
            }
            try {
                emailProcessor.processEmail(email.getId());
            } catch (Exception ex) {
                log.error("Error procesando email {}", email.getId(), ex);
                emailProcessor.markAsFailed(email.getId(), ex.getMessage());
            }
        }
    }
}
