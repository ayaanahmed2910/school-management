package com.school.management.exam;

import com.school.management.SchoolTest;
import com.school.management.email.entity.EmailMessage;
import com.school.management.email.repository.EmailMessageRepository;
import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ResultControllerTest extends SchoolTest {

    @Autowired EmailMessageRepository emailMessageRepository;

    UserAccount principal;
    String card;

    @BeforeEach
    void setUp() {
        principal = userAccountRepository.save(UserAccount.builder().school(school).email("head@test.com")
                .passwordHash("x").fullName("Head").role(Role.PRINCIPAL).build());
        card = "/exams/" + exam.getId() + "/report-cards/" + aisha.getId();
    }

    ResultActions publish(UserAccount who) throws Exception {
        return call(post(url("/exams/" + exam.getId() + "/publish")), who);
    }

    List<EmailMessage> emails() {
        return emailMessageRepository.findAll().stream().filter(e -> e.getSchool().getId().equals(school.getId())).toList();
    }

    @Test
    void familySeesTheReportCard_onlyAfterPublishing() throws Exception {
        giveMarks(exam, aisha, "80");
        for (UserAccount who : new UserAccount[]{parent, aisha.getStudent().getUser()}) {
            call(get(url(card)), who).andExpect(status().isBadRequest());
            call(get(url(card + "/pdf")), who).andExpect(status().isBadRequest());
        }
        assertThat(emails()).isEmpty();

        publish(principal).andExpect(status().isOk()).andExpect(jsonPath("$.emails").value(1));
        for (UserAccount who : new UserAccount[]{parent, aisha.getStudent().getUser()}) {
            call(get(url(card)), who).andExpect(status().isOk());
            byte[] pdf = call(get(url(card + "/pdf")), who).andExpect(status().isOk())
                    .andReturn().getResponse().getContentAsByteArray();
            assertThat(new PdfTextExtractor(new PdfReader(pdf)).getTextFromPage(1)).contains("aisha", "80 / 100", "80%, grade A, Pass");
        }
        assertThat(emails()).hasSize(1);
        assertThat(emails().getFirst().getAttachmentName()).isEqualTo("report-card-aisha-mid-term.pdf");

        publish(principal).andExpect(status().isBadRequest());                 // published already
        assertThat(emails()).hasSize(1);
    }

    @Test
    void missingMarks_canNotBePublished() throws Exception {
        publish(principal).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Marks are still missing for 1 of 1 students, e.g. aisha"));
    }

    @Test
    void hidingTheResults_alsoStopsTheEmails() throws Exception {
        giveMarks(exam, aisha, "80");
        publish(principal);
        call(post(url("/exams/" + exam.getId() + "/hide")), principal).andExpect(status().isNoContent());

        assertThat(emails()).isEmpty();
        call(get(url(card)), parent).andExpect(status().isBadRequest());
        publish(admin).andExpect(status().isOk());
        assertThat(emails()).hasSize(1);
    }

    @Test
    void principalWritesARemark() throws Exception {
        giveMarks(exam, aisha, "80");
        String remark = "{\"remark\":\"Very good work\"}";
        call(put(url(card + "/remark")).content(remark), principal).andExpect(status().isNoContent());
        call(get(url(card)), teacher).andExpect(jsonPath("$.remark").value("Very good work"));
        call(put(url(card + "/remark")).content("{\"remark\":\"\"}"), principal).andExpect(status().isNoContent());
        call(get(url(card)), teacher).andExpect(jsonPath("$.remark").isEmpty());

        // a student of another class has no card in this exam
        call(put(url("/exams/" + exam.getId() + "/report-cards/" + bilal.getId() + "/remark")).content(remark), principal)
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyPrincipalAndSchoolAdmin_decide() throws Exception {
        for (UserAccount who : new UserAccount[]{teacher, parent, aisha.getStudent().getUser()}) {
            publish(who).andExpect(status().isForbidden());
            call(post(url("/exams/" + exam.getId() + "/hide")), who).andExpect(status().isForbidden());
            call(put(url(card + "/remark")).content("{\"remark\":\"x\"}"), who).andExpect(status().isForbidden());
        }
    }
}
