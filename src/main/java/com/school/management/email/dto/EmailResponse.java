package com.school.management.email.dto;

import com.school.management.email.entity.EmailKind;
import com.school.management.email.entity.EmailStatus;

import java.time.Instant;

// one row of the email history (without the text and the PDF)
public record EmailResponse(Long id, EmailKind kind, String recipient, String subject, String attachmentName,
                            EmailStatus status, int attempts, Instant createdAt, Instant sentAt, String lastError) {
}
