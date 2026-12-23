package com.school.management.enrollment.service;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.enrollment.dto.EnrollmentRequest;
import com.school.management.enrollment.dto.EnrollmentResponse;
import com.school.management.enrollment.entity.Enrollment;
import com.school.management.enrollment.repository.EnrollmentRepository;
import com.school.management.student.entity.Student;
import com.school.management.student.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final AcademicYearRepository academicYearRepository;

    @Transactional
    public EnrollmentResponse enroll(Long schoolId, EnrollmentRequest request) {
        // Load every ID TOGETHER with schoolId: IDs from another school = "not found"
        Student student = studentRepository.findByIdAndSchoolId(request.studentId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", request.studentId()));
        SchoolClass schoolClass = schoolClassRepository.findByIdAndSchoolId(request.schoolClassId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", request.schoolClassId()));
        AcademicYear year = academicYearRepository.findByIdAndSchoolId(request.academicYearId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", request.academicYearId()));

        // Rule 1: one class per student per year
        if (enrollmentRepository.existsByStudentIdAndAcademicYearId(student.getId(), year.getId())) {
            throw new DuplicateResourceException("Student is already enrolled in " + year.getName());
        }

        // Rule 3: automatic roll no if not given
        int rollNo = request.rollNo() != null
                ? request.rollNo()
                : enrollmentRepository.maxRollNo(schoolClass.getId(), year.getId()) + 1;

        // Rule 2: roll no must be free
        if (enrollmentRepository.existsBySchoolClassIdAndAcademicYearIdAndRollNo(
                schoolClass.getId(), year.getId(), rollNo)) {
            throw new DuplicateResourceException("Roll no " + rollNo + " is already taken in " + schoolClass.getName());
        }

        Enrollment saved = enrollmentRepository.save(Enrollment.builder()
                .school(student.getSchool())
                .student(student)
                .schoolClass(schoolClass)
                .academicYear(year)
                .rollNo(rollNo)
                .build());
        return toResponse(saved);
    }

    public List<EnrollmentResponse> roster(Long schoolId, Long classId, Long yearId) {
        return enrollmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByRollNoAsc(schoolId, classId, yearId)
                .stream().map(this::toResponse).toList();
    }

    private EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(e.getId(),
                e.getStudent().getId(), e.getStudent().getUser().getFullName(), e.getStudent().getAdmissionNo(),
                e.getSchoolClass().getId(), e.getSchoolClass().getName(),
                e.getAcademicYear().getId(), e.getAcademicYear().getName(),
                e.getRollNo());
    }
}
