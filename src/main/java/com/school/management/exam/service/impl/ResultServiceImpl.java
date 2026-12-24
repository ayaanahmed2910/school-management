package com.school.management.exam.service.impl;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.email.entity.EmailKind;
import com.school.management.email.service.ParentEmails;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.dto.PublishResponse;
import com.school.management.exam.dto.RemarkRequest;
import com.school.management.exam.dto.ReportCard;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.entity.ReportRemark;
import com.school.management.exam.repository.ExamRepository;
import com.school.management.exam.repository.ReportRemarkRepository;
import com.school.management.exam.service.ReportCardPdf;
import com.school.management.exam.service.ReportCardService;
import com.school.management.exam.service.ResultService;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The school decides when students and parents may see the results
@Service
@RequiredArgsConstructor
@Transactional
public class ResultServiceImpl implements ResultService {

    private final ExamRepository examRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ReportRemarkRepository reportRemarkRepository;
    private final UserAccountRepository userAccountRepository;
    private final ReportCardService reportCardService;
    private final ParentEmails parentEmails;

    @Override
    public PublishResponse publish(Long schoolId, Long examId) {
        Exam exam = findExam(schoolId, examId);
        if (exam.getPublishedAt() != null) {
            throw new BusinessRuleException("The results of " + exam.getName() + " are already published");
        }
        Map<Enrollment, ReportCard> cards = new LinkedHashMap<>();
        enrollmentRepository.findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(
                        schoolId, exam.getSchoolClass().getId(), exam.getAcademicYear().getId())
                .forEach(e -> cards.put(e, reportCardService.build(exam, e)));

        // every mark must be there first
        List<String> missing = cards.values().stream()
                .filter(card -> "INCOMPLETE".equals(card.result())).map(ReportCard::studentName).toList();
        if (cards.isEmpty() || !missing.isEmpty()) {
            throw new BusinessRuleException(cards.isEmpty() ? "There are no students in this class"
                    : "Marks are still missing for " + missing.size() + " of " + cards.size() + " students, e.g. " + missing.getFirst());
        }

        exam.setPublishedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
        examRepository.flush();                       // two people clicked at the same moment: the second one stops here
        int emails = 0;
        for (Map.Entry<Enrollment, ReportCard> entry : cards.entrySet()) {
            emails += sendToParents(exam, entry.getKey(), entry.getValue());
        }
        return new PublishResponse(exam.getPublishedAt(), emails);
    }

    private int sendToParents(Exam exam, Enrollment enrollment, ReportCard card) {
        if (!parentEmails.isReady() || !parentEmails.hasParents(enrollment.getStudent())) {
            return 0;                                 // nobody to write to: don't make a PDF
        }
        return parentEmails.send(enrollment.getStudent(), EmailKind.REPORT_CARD,
                emailKey(exam) + enrollment.getId() + ":" + exam.getPublishedAt().toEpochMilli(),
                "Report card of " + card.studentName() + ", " + exam.getName(),
                new String[]{"The results of " + exam.getName() + " (" + card.academicYearName() + ") are published.",
                             "You can find the report card of " + card.studentName() + " in the attached PDF, and after you log in to EDUVANTA."},
                ReportCardPdf.fileName(card), ReportCardPdf.make(enrollment.getSchool().getName(), card));
    }

    private String emailKey(Exam exam) {
        return "report-card:" + exam.getId() + ":";
    }

    // e.g. a mistake was found. Emails that did not leave yet are stopped.
    @Override
    public void hide(Long schoolId, Long examId) {
        Exam exam = findExam(schoolId, examId);
        exam.setPublishedAt(null);
        parentEmails.stop(emailKey(exam));
    }

    @Override
    public void saveRemark(Long schoolId, Long examId, Long enrollmentId, Long userId, RemarkRequest request) {
        Exam exam = findExam(schoolId, examId);
        Enrollment enrollment = enrollmentRepository.findByIdAndSchoolId(enrollmentId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", enrollmentId));
        reportCardService.checkSameClass(exam, enrollment);

        ReportRemark remark = reportRemarkRepository.findByExamIdAndEnrollmentId(examId, enrollmentId)
                .orElseGet(() -> ReportRemark.builder().school(exam.getSchool()).exam(exam).enrollment(enrollment).build());
        remark.setRemark(request.remark().trim());
        remark.setWrittenBy(userAccountRepository.getReferenceById(userId));
        reportRemarkRepository.save(remark);
    }

    private Exam findExam(Long schoolId, Long examId) {
        return examRepository.findByIdAndSchoolId(examId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", examId));
    }
}
