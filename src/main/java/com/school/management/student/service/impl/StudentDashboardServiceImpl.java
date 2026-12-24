package com.school.management.student.service.impl;

import com.school.management.attendance.dto.AttendanceSummaryRow;
import com.school.management.attendance.service.AttendanceService;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.mapper.EnrollmentMapper;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.exam.service.ExamService;
import com.school.management.fee.service.FeeInvoiceService;
import com.school.management.parent.entity.ParentStudent;
import com.school.management.parent.repository.ParentStudentRepository;
import com.school.management.student.dto.StudentDashboardResponse;
import com.school.management.student.entity.Student;
import com.school.management.student.repository.StudentRepository;
import com.school.management.student.service.StudentDashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

// Only collects data. The rules stay in the attendance, exam and fee services.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentDashboardServiceImpl implements StudentDashboardService {

    private final StudentRepository studentRepository;
    private final ParentStudentRepository parentStudentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final AttendanceService attendanceService;
    private final ExamService examService;
    private final FeeInvoiceService feeInvoiceService;

    @Override
    public StudentDashboardResponse dashboard(Long schoolId, Long userId) {
        Student student = studentRepository.findByUserIdAndSchoolId(userId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Student with user", userId));
        return dashboardOf(schoolId, student);
    }

    @Override
    public StudentDashboardResponse childDashboard(Long schoolId, Long parentUserId, Long studentId) {
        // no link = not their child: answer 404, as if the student did not exist
        Student child = parentStudentRepository.findBySchoolIdAndParentIdAndStudentId(schoolId, parentUserId, studentId)
                .map(ParentStudent::getStudent)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
        return dashboardOf(schoolId, child);
    }

    private StudentDashboardResponse dashboardOf(Long schoolId, Student student) {
        String fullName = student.getUser().getFullName();

        Enrollment enrollment = enrollmentRepository
                .findBySchoolIdAndStudentIdAndAcademicYearCurrentTrue(schoolId, student.getId())
                .orElse(null);
        if (enrollment == null) {                    // not in a class this year
            return new StudentDashboardResponse(fullName, student.getAdmissionNo(),
                    null, null, List.of(), List.of());
        }

        Long classId = enrollment.getSchoolClass().getId();
        Long yearId = enrollment.getAcademicYear().getId();

        // the summary has the whole class: keep ONLY this student's row
        AttendanceSummaryRow attendance = attendanceService.summary(schoolId, classId, yearId, null, null).stream()
                .filter(row -> row.enrollmentId().equals(enrollment.getId()))
                .findFirst().orElse(null);

        return new StudentDashboardResponse(fullName, student.getAdmissionNo(),
                EnrollmentMapper.toResponse(enrollment), attendance,
                examService.list(schoolId, classId, yearId),
                feeInvoiceService.forStudent(schoolId, enrollment.getId()));
    }
}
