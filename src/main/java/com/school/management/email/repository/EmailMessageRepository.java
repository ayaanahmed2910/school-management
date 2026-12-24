package com.school.management.email.repository;

import com.school.management.email.dto.EmailResponse;
import com.school.management.email.entity.EmailMessage;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

public interface EmailMessageRepository extends JpaRepository<EmailMessage, Long> {

    boolean existsByDedupeKey(String dedupeKey);

    @Query("""
            select new com.school.management.email.dto.EmailResponse(e.id, e.kind, e.recipient, e.subject,
                   e.attachmentName, e.status, e.attempts, e.createdAt, e.sentAt, e.lastError)
            from EmailMessage e where e.school.id = :schoolId order by e.id desc
            """)
    List<EmailResponse> history(Long schoolId, Limit limit);

    // the oldest emails that may be sent now
    @Query("select e.id from EmailMessage e where e.status = 'WAITING' and e.nextTryAt <= :now order by e.id")
    List<Long> findDue(Instant now, Limit limit);

    // Take one email. The answer is 1 for the first who asks and 0 for everybody else.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update EmailMessage e set e.status = 'SENDING', e.attempts = e.attempts + 1, e.updatedAt = :now
            where e.id = :id and e.status = 'WAITING'
            """)
    int take(Long id, Instant now);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update EmailMessage e set e.status = 'SENT', e.sentAt = :now, e.updatedAt = :now,
                   e.lastError = null, e.attachment = null
            where e.id = :id
            """)
    void markSent(Long id, Instant now);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update EmailMessage e set e.status = 'WAITING', e.nextTryAt = :nextTry, e.updatedAt = :now, e.lastError = :error
            where e.id = :id
            """)
    void tryAgainAt(Long id, Instant nextTry, Instant now, String error);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update EmailMessage e set e.status = 'FAILED', e.updatedAt = :now, e.lastError = :error where e.id = :id")
    void markFailed(Long id, Instant now, String error);

    // The app stopped in the middle of sending. We can't know if the email left, so we do not send it again by ourselves.
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update EmailMessage e set e.status = 'FAILED', e.updatedAt = :now,
                   e.lastError = 'The server stopped while sending. It may have arrived.'
            where e.status = 'SENDING' and e.updatedAt < :before
            """)
    int failInterrupted(Instant before, Instant now);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update EmailMessage e set e.deleted = true, e.updatedAt = :now
            where e.status <> 'SENT' and e.dedupeKey like concat(:keyStart, '%')
            """)
    void stop(String keyStart, Instant now);

    // the school admin clicked "Try again"
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update EmailMessage e set e.status = 'WAITING', e.attempts = 0, e.nextTryAt = :now, e.updatedAt = :now
            where e.id = :id and e.school.id = :schoolId and e.status = 'FAILED'
            """)
    int retry(Long schoolId, Long id, Instant now);
}
