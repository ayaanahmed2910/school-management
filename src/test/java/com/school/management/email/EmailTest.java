package com.school.management.email;

import com.school.management.SchoolTest;
import com.school.management.email.entity.EmailMessage;
import com.school.management.email.entity.EmailStatus;
import com.school.management.email.repository.EmailMessageRepository;
import com.school.management.email.service.EmailSender;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.MailSendException;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class EmailTest extends SchoolTest {

    @Autowired EmailMessageRepository emailMessageRepository;
    @Autowired EmailSender emailSender;

    @BeforeEach
    void fakeMail() {
        when(mailSender.createMimeMessage()).thenAnswer(x -> new MimeMessage((Session) null));
    }

    ResultActions mark(String status, LocalDate date) throws Exception {
        return call(put(url("/attendance")).content("""
                {"schoolClassId":%d,"academicYearId":%d,"date":"%s","entries":[{"enrollmentId":%d,"status":"%s"}]}
                """.formatted(ownClass.getId(), year.getId(), date, aisha.getId(), status)), admin).andExpect(status().isOk());
    }

    List<EmailMessage> emails() {
        return emailMessageRepository.findAll().stream().filter(e -> e.getSchool().getId().equals(school.getId())).toList();
    }

    @Test
    void absentToday_theParentGetsOneEmail() throws Exception {
        mark("ABSENT", LocalDate.now());
        mark("ABSENT", LocalDate.now());                         // saved again: no second email

        assertThat(emails()).hasSize(1);
        assertThat(emails().getFirst().getRecipient()).isEqualTo("sara@test.com");
        assertThat(emails().getFirst().getSubject()).isEqualTo("aisha is absent today");

        emailSender.sendWaiting();
        emailSender.sendWaiting();
        verify(mailSender, times(1)).send(any(MimeMessage.class));
        assertThat(emails().getFirst().getStatus()).isEqualTo(EmailStatus.SENT);
    }

    @Test
    void correction_isTold_butOldDaysAndLeaveAreNot() throws Exception {
        mark("ABSENT", LocalDate.now().minusDays(1));
        mark("LEAVE", LocalDate.now());
        assertThat(emails()).isEmpty();

        mark("PRESENT", LocalDate.now());
        mark("ABSENT", LocalDate.now());
        mark("PRESENT", LocalDate.now());                        // back again: this is news too
        assertThat(emails()).hasSize(3).allMatch(e -> e.getSubject().startsWith("Correction: "));
    }

    @Test
    void gmailFails_weTryAgainLater_andAfterFiveTriesItIsFailed() throws Exception {
        doThrow(new MailSendException("no internet")).when(mailSender).send(any(MimeMessage.class));
        mark("ABSENT", LocalDate.now());
        Long id = emails().getFirst().getId();

        emailSender.sendWaiting();
        emailSender.sendWaiting();                               // too early for the second try
        EmailMessage email = emails().getFirst();
        assertThat(email.getStatus()).isEqualTo(EmailStatus.WAITING);
        assertThat(email.getAttempts()).isEqualTo(1);
        assertThat(email.getNextTryAt()).isAfter(Instant.now());

        for (int i = 0; i < 4; i++) {                            // the waiting time is over
            emailMessageRepository.tryAgainAt(id, Instant.now().minusSeconds(1), Instant.now(), "x");
            emailSender.sendWaiting();
        }
        assertThat(emails().getFirst().getStatus()).isEqualTo(EmailStatus.FAILED);
        assertThat(emails().getFirst().getLastError()).contains("no internet");

        call(post(url("/emails/" + id + "/retry")), parent).andExpect(status().isForbidden());
        call(post(url("/emails/" + id + "/retry")), admin).andExpect(status().isNoContent());
        call(post(url("/emails/" + id + "/retry")), admin).andExpect(status().isBadRequest());     // is waiting already
        doNothing().when(mailSender).send(any(MimeMessage.class));
        emailSender.sendWaiting();
        call(get(url("/emails")), admin).andExpect(jsonPath("$.ready").value(true))
                .andExpect(jsonPath("$.emails[0].status").value("SENT"));
    }

    @Test
    void theServerStoppedWhileSending_theEmailIsNotSentTwice() throws Exception {
        mark("ABSENT", LocalDate.now());
        Long id = emails().getFirst().getId();
        emailMessageRepository.take(id, Instant.now().minusSeconds(3600));
        assertThat(emailMessageRepository.take(id, Instant.now())).isZero();      // only one can take it

        emailSender.sendWaiting();
        verify(mailSender, never()).send(any(MimeMessage.class));
        assertThat(emails().getFirst().getStatus()).isEqualTo(EmailStatus.FAILED);
    }
}
