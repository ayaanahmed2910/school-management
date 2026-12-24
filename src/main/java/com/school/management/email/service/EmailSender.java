package com.school.management.email.service;

import com.school.management.email.entity.EmailMessage;
import com.school.management.email.repository.EmailMessageRepository;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.data.domain.Limit;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

// The background job. Every few seconds it sends the emails that are waiting.
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailSender {

    private static final int AT_ONCE = 20;
    // how long to wait after the 1st, 2nd, 3rd and 4th failed try. The 5th try is the last one.
    private static final List<Duration> WAITS = List.of(Duration.ofMinutes(1), Duration.ofMinutes(5),
            Duration.ofMinutes(30), Duration.ofHours(2));

    private final EmailMessageRepository emailMessageRepository;
    private final EmailSettings emailSettings;
    private final ObjectProvider<JavaMailSender> mailSender;

    @Scheduled(initialDelayString = "${app.mail.send-every-ms:10000}", fixedDelayString = "${app.mail.send-every-ms:10000}")
    public void sendWaiting() {
        if (!emailSettings.isReady()) {
            return;
        }
        Instant now = Instant.now();
        emailMessageRepository.failInterrupted(now.minus(Duration.ofMinutes(10)), now);
        for (Long id : emailMessageRepository.findDue(now, Limit.of(AT_ONCE))) {
            if (emailMessageRepository.take(id, Instant.now()) == 1) {
                sendOne(emailMessageRepository.findById(id).orElseThrow());
            }
        }
    }

    // No database transaction is open while we talk to Gmail
    private void sendOne(EmailMessage email) {
        try {
            mailSender.getObject().send(toMimeMessage(email));
        } catch (MailException | MessagingException | UnsupportedEncodingException ex) {
            handleFailure(email, ex);
            return;
        }
        emailMessageRepository.markSent(email.getId(), Instant.now());
    }

    private void handleFailure(EmailMessage email, Exception ex) {
        log.warn("Email {} was not sent (try {}): {}", email.getId(), email.getAttempts(), ex.getClass().getSimpleName());
        String error = shortReason(ex);
        Instant now = Instant.now();
        if (email.getAttempts() > WAITS.size()) {
            emailMessageRepository.markFailed(email.getId(), now, error);
        } else {
            emailMessageRepository.tryAgainAt(email.getId(), now.plus(WAITS.get(email.getAttempts() - 1)), now, error);
        }
    }

    private String shortReason(Exception ex) {
        if (ex instanceof MailAuthenticationException) {
            return "Gmail refused the login. Check the Gmail address and the app password.";
        }
        if (ex instanceof MailSendException && ex.getCause() instanceof MessagingException
                && ex.getMessage().startsWith("Mail server connection failed")) {
            return "Can't reach Gmail. Check the internet connection of the server.";
        }
        String text = ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage();
        return text.length() > 500 ? text.substring(0, 500) : text;
    }

    private MimeMessage toMimeMessage(EmailMessage email) throws MessagingException, UnsupportedEncodingException {
        MimeMessage message = mailSender.getObject().createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, email.getAttachment() != null, "UTF-8");
        helper.setFrom(emailSettings.from(), "EDUVANTA");
        helper.setTo(emailSettings.receiverFor(email.getRecipient()));
        helper.setSubject(emailSettings.isTestMode()
                ? "[Test, for " + email.getRecipient() + "] " + email.getSubject() : email.getSubject());
        helper.setText(email.getBody(), true);
        if (email.getAttachment() != null) {
            helper.addAttachment(email.getAttachmentName(), new ByteArrayResource(email.getAttachment()), "application/pdf");
        }
        return message;
    }
}
