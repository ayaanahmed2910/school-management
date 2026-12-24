package com.school.management.email.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

// The email settings from application.yml. The password stays in Spring's own mail settings.
@Component
public class EmailSettings {

    private final String username;
    private final String onlyTo;

    public EmailSettings(@Value("${spring.mail.username:}") String username,
                         @Value("${app.mail.only-to:}") String onlyTo) {
        this.username = username.trim();
        this.onlyTo = onlyTo.trim();
    }

    public boolean isReady() {
        return !username.isEmpty();
    }

    public String from() {
        return username;
    }

    // while testing, no email may reach a real parent
    public boolean isTestMode() {
        return !onlyTo.isEmpty();
    }

    public String receiverFor(String recipient) {
        return isTestMode() ? onlyTo : recipient;
    }
}
