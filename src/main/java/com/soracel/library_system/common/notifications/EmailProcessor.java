package com.soracel.library_system.common.notifications;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.model.EmailOutbox;
import com.soracel.library_system.repository.EmailOutboxRepository;
import com.soracel.library_system.service.EmailService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class EmailProcessor {

    private final EmailOutboxRepository emailOutboxRepository;
    private final EmailService emailService;

    @Transactional
    public void processEmail(Long emailId){
        EmailOutbox email = emailOutboxRepository
                .findById(emailId)
                .orElseThrow(() -> new NotFoundException("Email no encontrado"));

        emailService.sendEmailWithTemplate(email.getEmailType(), email.getRecipient(), email.getPayload());

    }

    @Transactional
    public void markAsFailed(Long id, String message) {
        EmailOutbox email = emailOutboxRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("email no encontrado"));
        email.setErrorMessage(message);
        email.setRetryCount(email.getRetryCount()+1);
    }
}
