package com.soracel.library_system.service.impl;

import com.soracel.library_system.domain.EmailType;
import com.soracel.library_system.exception.NotFoundException;
import com.soracel.library_system.model.EmailOutbox;
import com.soracel.library_system.repository.EmailOutboxRepository;
import com.soracel.library_system.service.EmailService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.AllArgsConstructor;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.time.LocalDateTime;
import java.util.Map;

@Service
@AllArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender javaMailSender;
    private final TemplateEngine  templateEngine;
    private final EmailOutboxRepository  emailOutboxRepository;

    @Override
    public void sendEmail(String recipient, String subject, String body) {
        try {
            MimeMessage mimeMessage = javaMailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");
            helper.setSubject(subject);
            helper.setText(body, true);
            helper.setTo(recipient);
            javaMailSender.send(mimeMessage);
        } catch (MailException | MessagingException me) {
            throw new MailSendException("Hubo un error al enviar el correo");
        }
    }

    @Override
    public void sendEmailWithTemplate(EmailType emailType, String recipient, Map<String, Object> data) {
        Context ctx = new Context();
        String template;
        String subject;
        switch (emailType) {
            case ACCOUNT_ACTIVATION -> {
                template = "email/account-activation";
                subject = "Activa tu cuenta";
            }
            case PASSWORD_RESET -> {
                template = "email/reset-pass-notification";
                subject = "Restablecimiento de contraseña";
            }
            case PASSWORD_RESET_CONFIRMATION -> {
                template = "email/reset-pass-succeeded";
                subject = "Has restablecido tu contraseña";
            }
            case RESERVATION_AVAILABLE -> {
                template = "email/reservation-notification";
                subject = "Reserva de libro disponible";
            }
            case PAYMENT_FAILED -> {
                template = "email/payment-failed";
                subject = "Pago de suscripción fallido";
            }
            case FINE_SUCCEEDED -> {
                template = "email/fine-succeeded";
                subject = "Pago de multa exitoso";
            }
            case SUBSCRIPTION_SUCCEEDED -> {
                template = "email/subscription-succeeded";
                subject = "Pago de suscripción exitoso";
            }
            case SUBSCRIPTION_CANCELED -> {
                template = "email/subscription-canceled";
                subject = "Solicitud para cancelar suscripción";
            }
            default -> throw new NotFoundException("El tipo de email es incorrecto: " +  emailType);

        }
        ctx.setVariable("data", data);
        String htmlContent = templateEngine.process(template, ctx);
        sendEmail(recipient, subject, htmlContent);
    }

    @Override
    public void registerEmailData(String recipient,
                                  EmailType emailType,
                                  Map<String, Object> payload) {

        EmailOutbox emailOutbox = EmailOutbox.builder()
                .recipient(recipient)
                .emailType(emailType)
                .payload(payload)
                .nextAttemptAt(LocalDateTime.now())
                .build();
        emailOutboxRepository.save(emailOutbox);

    }
}
