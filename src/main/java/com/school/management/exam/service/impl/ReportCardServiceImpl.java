package com.school.management.exam.service.impl;

import com.school.management.academic.service.GradeScaleService;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.dto.ReportCard;
import com.school.management.exam.dto.ReportCardLine;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.entity.ExamSubject;
import com.school.management.exam.entity.Mark;
import com.school.management.exam.repository.ExamRepository;
import com.school.management.exam.repository.MarkRepository;
import com.school.management.exam.service.ReportCardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReportCardServiceImpl implements ReportCardService {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final ExamRepository examRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final MarkRepository markRepository;
    private final GradeScaleService gradeScaleService;

    @Override
    public ReportCard reportCard(Long schoolId, Long examId, Long enrollmentId, Long userId, String role) {
        Exam exam = examRepository.findByIdAndSchoolId(examId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam", examId));
        Enrollment enrollment = enrollmentRepository.findByIdAndSchoolId(enrollmentId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Enrollment", enrollmentId));

        // Rule 1: the student must be in the class + year of this exam
        if (!enrollment.getSchoolClass().getId().equals(exam.getSchoolClass().getId())
                || !enrollment.getAcademicYear().getId().equals(exam.getAcademicYear().getId())) {
            throw new BusinessRuleException("This student is not in " + exam.getSchoolClass().getName()
                    + " for " + exam.getName());
        }
        // Rule 2: a student may see ONLY their own report card
        if ("STUDENT".equals(role) && !enrollment.getStudent().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Students can only see their own report card");
        }

        // paper id -> this student's mark
        Map<Long, Mark> markByPaper = markRepository.findByEnrollmentIdAndExamSubjectExamId(enrollmentId, examId)
                .stream().collect(Collectors.toMap(m -> m.getExamSubject().getId(), Function.identity()));

        List<ReportCardLine> lines = new ArrayList<>();
        BigDecimal totalObtained = BigDecimal.ZERO;
        BigDecimal totalMax = BigDecimal.ZERO;
        boolean anyMissing = false;
        boolean anyFailed = false;

        List<ExamSubject> papers = exam.getSubjects().stream()
                .sorted(Comparator.comparing(p -> p.getSubject().getName()))   // A to Z
                .toList();

        for (ExamSubject paper : papers) {
            String subjectName = paper.getSubject().getName();
            totalMax = totalMax.add(paper.getMaxMarks());
            Mark mark = markByPaper.get(paper.getId());

            if (mark == null) {                       // teacher hasn't entered it yet
                anyMissing = true;
                lines.add(new ReportCardLine(subjectName, paper.getMaxMarks(), paper.getPassMarks(),
                        null, false, null, "PENDING"));
            } else if (mark.isAbsent()) {             // absent counts as 0 and fail
                anyFailed = true;
                lines.add(new ReportCardLine(subjectName, paper.getMaxMarks(), paper.getPassMarks(),
                        null, true, "AB", "ABSENT"));
            } else {
                BigDecimal marks = mark.getMarksObtained();
                totalObtained = totalObtained.add(marks);
                boolean passed = marks.compareTo(paper.getPassMarks()) >= 0;
                if (!passed) {
                    anyFailed = true;
                }
                String grade = gradeScaleService.gradeFor(schoolId, percent(marks, paper.getMaxMarks()));
                lines.add(new ReportCardLine(subjectName, paper.getMaxMarks(), paper.getPassMarks(),
                        marks, false, grade, passed ? "PASS" : "FAIL"));
            }
        }

        BigDecimal percent = percent(totalObtained, totalMax);
        String result = anyMissing ? "INCOMPLETE" : (anyFailed ? "FAIL" : "PASS");
        String grade = anyMissing ? null : gradeScaleService.gradeFor(schoolId, percent);

        return new ReportCard(enrollment.getStudent().getUser().getFullName(),
                enrollment.getStudent().getAdmissionNo(), enrollment.getRollNo(),
                exam.getSchoolClass().getName(), exam.getAcademicYear().getName(), exam.getName(),
                lines, totalObtained, totalMax, percent, grade, result);
    }

    // part / whole * 100, rounded to 2 decimals (e.g. 80.00)
    private BigDecimal percent(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return part.multiply(HUNDRED).divide(whole, 2, RoundingMode.HALF_UP);
    }
}
