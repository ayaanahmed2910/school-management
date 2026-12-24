package com.school.management.email.service.impl;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.email.dto.EmailHistoryResponse;
import com.school.management.email.entity.EmailMessage;
import com.school.management.email.repository.EmailMessageRepository;
import com.school.management.email.service.EmailService;
import com.school.management.email.service.EmailSettings;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EmailServiceImpl implements EmailService {

    private static final int HISTORY_SIZE = 200;

    private final EmailMessageRepository emailMessageRepository;
    private final EmailSettings emailSettings;

    // Joins the transaction of the caller: if saving the attendance fails, there is no email either
    @Override
    @Transactional
    public void queue(EmailMessage email) {
        if (emailSettings.isReady() && !emailMessageRepository.existsByDedupeKey(email.getDedupeKey())) {
            emailMessageRepository.save(email);
        }
    }

    @Override
    @Transactional
    public void stop(String keyStart) {
        emailMessageRepository.stop(keyStart, Instant.now());
    }

    @Override
    public boolean isReady() {
        return emailSettings.isReady();
    }

    @Override
    public EmailHistoryResponse history(Long schoolId) {
        return new EmailHistoryResponse(emailSettings.isReady(), emailSettings.isTestMode(),
                emailMessageRepository.history(schoolId, Limit.of(HISTORY_SIZE)));
    }

    @Override
    @Transactional
    public void retry(Long schoolId, Long emailId) {
        if (emailMessageRepository.retry(schoolId, emailId, Instant.now()) == 0) {
            throw new BusinessRuleException("Only an email that failed can be sent again");
        }
    }
}
