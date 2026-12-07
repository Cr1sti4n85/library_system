package com.soracel.library_system.service;

import com.soracel.library_system.domain.EmailStatus;
import com.soracel.library_system.domain.EmailType;

import java.util.Map;

public interface EmailService {

    void sendEmail(String recipient, String subject, String body);

    void sendEmailWithTemplate(EmailType emailType,String recipient, Map<String, Object> data);

    void registerEmailData(String recipient,
                           EmailType emailType,
                           Map<String, Object> payload);
}
