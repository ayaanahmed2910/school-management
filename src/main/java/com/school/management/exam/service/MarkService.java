package com.school.management.exam.service;

import com.school.management.assignment.repository.TeachingAssignmentRepository;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.dto.MarkRow;
import com.school.management.exam.dto.MarkSheetRequest;
import com.school.management.exam.entity.Exam;
import com.school.management.exam.entity.ExamSubject;
import com.school.management.exam.entity.Mark;
import com.school.management.exam.repository.ExamSubjectRepository;
import com.school.management.exam.repository.MarkRepository;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MarkService {

    private final MarkRepository markRepository;
    private final ExamSubjectRepository examSubjectRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final UserAccountRepository userAccountRepository;

    @Transactional
    public List<MarkRow> saveMarks(Long schoolId, Long examId, Long examSubjectId,
                                   Long userId, String role, MarkSheetRequest request) {
        ExamSubject paper = findPaper(schoolId, examId, examSubjectId);
        Exam exam = paper.getExam();
        Long classId = exam.getSchoolClass().getId();
        Long yearId = exam.getAcademicYear().getId();

        // Rule 1: a teacher may enter marks ONLY for a subject they teach to this class
        if ("TEACHER".equals(role) && !teachingAssignmentRepository
                .existsByTeacherUserIdAndSchoolClassIdAndSubjectIdAndAcademicYearId(
                        userId, classId, paper.getSubject().getId(), yearId)) {
            throw new AccessDeniedException("Only the " + paper.getSubject().getName() + " teacher of "
                    + exam.getSchoolClass().getName() + " can enter these marks");
        }

        Map<Long, Enrollment> roster = enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, classId, yearId)
                .stream().collect(Collectors.toMap(Enrollment::getId, Function.identity()));

        Map<Long, Mark> existing = markRepository.findByExamSubjectId(paper.getId())
                .stream().collect(Collectors.toMap(m -> m.getEnrollment().getId(), Function.identity()));

        UserAccount enteredBy = userAccountRepository.getReferenceById(userId);

        for (MarkSheetRequest.Entry entry : request.entries()) {
            // Rule 2: the student must be in this class this year
            Enrollment enrollment = roster.get(entry.enrollmentId());
            if (enrollment == null) {
                throw new BusinessRuleException("Enrollment " + entry.enrollmentId() + " is not in "
                        + exam.getSchoolClass().getName());
            }

            // Rule 3: absent = no marks; present = marks between 0 and max
            BigDecimal marks = entry.absent() ? null : entry.marksObtained();
            if (!entry.absent()) {
                if (marks == null) {
                    throw new BusinessRuleException("Marks are missing for roll no " + enrollment.getRollNo());
                }
                if (marks.compareTo(paper.getMaxMarks()) > 0) {
                    throw new BusinessRuleException("Marks for roll no " + enrollment.getRollNo()
                            + " cannot be more than " + paper.getMaxMarks());
                }
            }

            Mark mark = existing.get(enrollment.getId());
            if (mark == null) {                       // first time: INSERT
                mark = markRepository.save(Mark.builder()
                        .school(enrollment.getSchool()).examSubject(paper).enrollment(enrollment)
                        .marksObtained(marks).absent(entry.absent()).enteredBy(enteredBy).build());
                existing.put(enrollment.getId(), mark);
            } else {                                  // correction: UPDATE
                mark.setMarksObtained(marks);
                mark.setAbsent(entry.absent());
                mark.setEnteredBy(enteredBy);
            }
        }
        return sheet(schoolId, paper);
    }

    public List<MarkRow> marks(Long schoolId, Long examId, Long examSubjectId) {
        return sheet(schoolId, findPaper(schoolId, examId, examSubjectId));
    }

    // the whole class for one paper; students without marks show null
    private List<MarkRow> sheet(Long schoolId, ExamSubject paper) {
        Map<Long, Mark> byEnrollment = markRepository.findByExamSubjectId(paper.getId())
                .stream().collect(Collectors.toMap(m -> m.getEnrollment().getId(), Function.identity()));

        return enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId,
                        paper.getExam().getSchoolClass().getId(), paper.getExam().getAcademicYear().getId())
                .stream()
                .map(e -> {
                    String name = e.getStudent().getUser().getFullName();
                    Mark m = byEnrollment.get(e.getId());
                    if (m == null) {
                        return new MarkRow(e.getId(), e.getRollNo(), name, null, false, null);
                    }
                    boolean passed = !m.isAbsent() && m.getMarksObtained().compareTo(paper.getPassMarks()) >= 0;
                    return new MarkRow(e.getId(), e.getRollNo(), name, m.getMarksObtained(), m.isAbsent(), passed);
                })
                .toList();
    }

    private ExamSubject findPaper(Long schoolId, Long examId, Long examSubjectId) {
        return examSubjectRepository.findByIdAndExamIdAndSchoolId(examSubjectId, examId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Exam subject", examSubjectId));
    }
}
