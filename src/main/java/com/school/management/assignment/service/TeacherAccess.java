package com.school.management.assignment.service;

import com.school.management.assignment.repository.TeachingAssignmentRepository;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.repository.ExamRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;

// A teacher sees only their OWN classes: the class they are class teacher of,
// and every class they teach a subject to. Other roles are not limited here.
@Component("teacherAccess")   // the name we use inside @PreAuthorize
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherAccess {

    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final ExamRepository examRepository;

    public boolean toClass(Long classId, Long yearId) {
        return teacherUserId().map(id -> teachingAssignmentRepository.isOwnClass(id, classId, yearId)).orElse(true);
    }

    public boolean toExam(Long examId) {
        // an exam that does not exist: let the service answer 404
        return teacherUserId().isEmpty() || examRepository.findById(examId)
                .map(exam -> toClass(exam.getSchoolClass().getId(), exam.getAcademicYear().getId()))
                .orElse(true);
    }

    public boolean toStudent(Long schoolId, Long studentId) {
        return teacherUserId().isEmpty() || enrollmentRepository
                .findBySchoolIdAndStudentIdAndAcademicYearCurrentTrue(schoolId, studentId)
                .map(e -> toClass(e.getSchoolClass().getId(), e.getAcademicYear().getId()))
                .orElse(false);
    }

    // the ids of the teacher's own classes this year. Empty Optional = not a teacher, so no limit.
    public Optional<Set<Long>> ownClassIds(Long schoolId) {
        return teacherUserId().map(id -> teachingAssignmentRepository.ownClassIds(schoolId, id));
    }

    private Optional<Long> teacherUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt && "TEACHER".equals(jwt.getToken().getClaimAsString("role"))) {
            return Optional.of(Long.valueOf(jwt.getToken().getSubject()));
        }
        return Optional.empty();
    }
}
