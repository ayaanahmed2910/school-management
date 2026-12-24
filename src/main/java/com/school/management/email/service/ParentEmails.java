package com.school.management.email.service;

import com.school.management.email.entity.EmailKind;
import com.school.management.email.entity.EmailMessage;
import com.school.management.parent.entity.ParentStudent;
import com.school.management.parent.repository.ParentStudentRepository;
import com.school.management.school.entity.School;
import com.school.management.student.entity.Student;
import com.school.management.user.entity.UserAccount;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

// Sends one piece of news about a student to each of their parents
@Component
@RequiredArgsConstructor
public class ParentEmails {

    private final EmailService emailService;
    private final ParentStudentRepository parentStudentRepository;

    public boolean isReady() {
        return emailService.isReady();
    }

    public boolean hasParents(Student student) {
        return parentStudentRepository.existsByStudentId(student.getId());
    }

    // key = names this news, e.g. "receipt:15". Together with the parent it can exist only once.
    // The answer is the number of parents.
    public int send(Student student, EmailKind kind, String key, String subject, String[] paragraphs,
                     String attachmentName, byte[] attachment) {
        School school = student.getSchool();
        List<UserAccount> parents = parentStudentRepository
                .findBySchoolIdAndStudentIdOrderByIdAsc(school.getId(), student.getId()).stream()
                .map(ParentStudent::getParent).filter(UserAccount::isActive).toList();
        for (UserAccount parent : parents) {
            emailService.queue(EmailMessage.builder()
                    .school(school).kind(kind).recipient(parent.getEmail()).subject(subject)
                    .body(EmailTemplate.page(school.getName(), subject, greet(parent, paragraphs)))
                    .attachmentName(attachmentName).attachment(attachment)
                    .dedupeKey(key + ":parent:" + parent.getId()).build());
        }
        return parents.size();
    }

    // stops the emails of this news that did not leave yet
    public void stop(String keyStart) {
        emailService.stop(keyStart);
    }

    private String[] greet(UserAccount parent, String[] paragraphs) {
        String[] all = new String[paragraphs.length + 1];
        all[0] = "Dear " + parent.getFullName() + ",";
        System.arraycopy(paragraphs, 0, all, 1, paragraphs.length);
        return all;
    }
}
