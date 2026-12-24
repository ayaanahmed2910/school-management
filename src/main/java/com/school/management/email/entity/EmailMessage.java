package com.school.management.email.entity;

import com.school.management.common.entity.BaseEntity;
import com.school.management.school.entity.School;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLRestriction;

import java.time.Instant;

@Getter
@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "email_message")
@SQLRestriction("deleted = false")
public class EmailMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "school_id", nullable = false)
    private School school;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, length = 20)
    private EmailKind kind;

    @Column(name = "recipient", nullable = false)
    private String recipient;

    @Column(name = "subject", nullable = false)
    private String subject;

    @Column(name = "body", nullable = false, columnDefinition = "text")
    private String body;                 // HTML

    @Column(name = "attachment_name", length = 150)
    private String attachmentName;

    @Column(name = "attachment")
    private byte[] attachment;           // a PDF, or null

    @Column(name = "dedupe_key", nullable = false, length = 150)
    private String dedupeKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 10)
    private EmailStatus status = EmailStatus.WAITING;

    @Column(name = "attempts", nullable = false)
    private int attempts = 0;

    @Column(name = "next_try_at", nullable = false)
    private Instant nextTryAt = Instant.now();

    @Column(name = "sent_at")
    private Instant sentAt;

    @Column(name = "last_error", length = 500)
    private String lastError;

    @Builder
    public EmailMessage(School school, EmailKind kind, String recipient, String subject, String body,
                        String attachmentName, byte[] attachment, String dedupeKey) {
        this.school = school;
        this.kind = kind;
        this.recipient = recipient;
        this.subject = subject;
        this.body = body;
        this.attachmentName = attachmentName;
        this.attachment = attachment;
        this.dedupeKey = dedupeKey;
    }
}
