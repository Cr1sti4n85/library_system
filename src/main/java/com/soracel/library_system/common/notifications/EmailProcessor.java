package com.soracel.library_system.common.notifications;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.model.EmailOutbox;
import com.soracel.library_system.repository.EmailOutboxRepository;
import com.soracel.library_system.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EmailProcessor {

    private final EmailOutboxRepository emailOutboxRepository;
    private final EmailService emailService;
    private static final List<Long> RETRY_DELAYS = List.of(600L, 1800L); //in seconds


    @Transactional
    public void processEmail(Long emailId){
        EmailOutbox email = emailOutboxRepository
                .findById(emailId)
                .orElseThrow(() -> new NotFoundException("Email no encontrado"));

        emailService.sendEmailWithTemplate(email.getEmailType(), email.getRecipient(), email.getPayload());
        email.setStatus(EmailStatus.SENT);
        email.setSentAt(LocalDateTime.now());
        emailOutboxRepository.save(email);
    }

    @Transactional
    public void handleFailure(Long id, String message) {
        EmailOutbox email = emailOutboxRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Email no encontrado"));

        if (email.getRetryCount() >= email.getMaxRetries()){
            email.setStatus(EmailStatus.FAILED);
        } else {
            long delay = RETRY_DELAYS.get(email.getRetryCount());
            email.setRetryCount(email.getRetryCount()+1);
            email.setNextAttemptAt(LocalDateTime.now().plusSeconds(delay));
        }
        email.setErrorMessage(message);
        emailOutboxRepository.save(email);
    }
}
