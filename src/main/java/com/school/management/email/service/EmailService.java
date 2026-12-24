package com.school.management.email.service;

import com.school.management.email.dto.EmailHistoryResponse;
import com.school.management.email.entity.EmailMessage;

public interface EmailService {

    // Saves the email; it is sent in the background. Does nothing if Gmail is not set up,
    // or if the same email (dedupeKey) was made before.
    void queue(EmailMessage email);

    // removes the emails that did not leave yet and whose key starts like this
    void stop(String keyStart);

    boolean isReady();

    EmailHistoryResponse history(Long schoolId);

    void retry(Long schoolId, Long emailId);
}
