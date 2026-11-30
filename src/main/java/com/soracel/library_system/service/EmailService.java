package com.soracel.library_system.service;

public interface EmailService {

    void sendEmail(String recipient, String subject, String body);
    void sendEmailWithTemplate(String recipient, String subject, String template, Object model);
}
