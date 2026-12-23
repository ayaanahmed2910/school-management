package com.school.management.assignment.service;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.assignment.dto.*;
import com.school.management.assignment.entity.ClassTeacher;
import com.school.management.assignment.entity.TeachingAssignment;
import com.school.management.assignment.repository.ClassTeacherRepository;
import com.school.management.assignment.repository.TeachingAssignmentRepository;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.teacher.entity.Teacher;
import com.school.management.teacher.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentService {

    private final ClassTeacherRepository classTeacherRepository;
    private final TeachingAssignmentRepository teachingAssignmentRepository;
    private final TeacherRepository teacherRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final SubjectRepository subjectRepository;
    private final AcademicYearRepository academicYearRepository;

    // ---------- class teacher ----------

    @Transactional
    public ClassTeacherResponse assignClassTeacher(Long schoolId, ClassTeacherRequest request) {
        Teacher teacher = findTeacher(schoolId, request.teacherId());
        SchoolClass schoolClass = findClass(schoolId, request.schoolClassId());
        AcademicYear year = findYear(schoolId, request.academicYearId());

        if (classTeacherRepository.existsBySchoolClassIdAndAcademicYearId(schoolClass.getId(), year.getId())) {
            throw new DuplicateResourceException(schoolClass.getName() + " already has a class teacher in " + year.getName());
        }
        if (classTeacherRepository.existsByTeacherIdAndAcademicYearId(teacher.getId(), year.getId())) {
            throw new DuplicateResourceException("This teacher is already a class teacher in " + year.getName());
        }

        ClassTeacher saved = classTeacherRepository.save(ClassTeacher.builder()
                .school(teacher.getSchool()).schoolClass(schoolClass)
                .academicYear(year).teacher(teacher).build());
        return toResponse(saved);
    }

    public List<ClassTeacherResponse> classTeachers(Long schoolId, Long yearId) {
        return classTeacherRepository
                .findBySchoolIdAndAcademicYearIdOrderBySchoolClassDisplayOrderAsc(schoolId, yearId)
                .stream().map(this::toResponse).toList();
    }

    // ---------- teaching assignment ----------

    @Transactional
    public TeachingAssignmentResponse assignSubject(Long schoolId, TeachingAssignmentRequest request) {
        Teacher teacher = findTeacher(schoolId, request.teacherId());
        SchoolClass schoolClass = findClass(schoolId, request.schoolClassId());
        Subject subject = subjectRepository.findByIdAndSchoolId(request.subjectId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", request.subjectId()));
        AcademicYear year = findYear(schoolId, request.academicYearId());

        if (teachingAssignmentRepository.existsBySchoolClassIdAndSubjectIdAndAcademicYearId(
                schoolClass.getId(), subject.getId(), year.getId())) {
            throw new DuplicateResourceException(subject.getName() + " in " + schoolClass.getName()
                    + " already has a teacher in " + year.getName());
        }

        TeachingAssignment saved = teachingAssignmentRepository.save(TeachingAssignment.builder()
                .school(teacher.getSchool()).teacher(teacher).schoolClass(schoolClass)
                .subject(subject).academicYear(year).build());
        return toResponse(saved);
    }

    public List<TeachingAssignmentResponse> teachingAssignments(Long schoolId, Long classId, Long yearId) {
        return teachingAssignmentRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderBySubjectNameAsc(schoolId, classId, yearId)
                .stream().map(this::toResponse).toList();
    }

    // ---------- helpers: always load WITH schoolId ----------

    private Teacher findTeacher(Long schoolId, Long id) {
        return teacherRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
    }

    private SchoolClass findClass(Long schoolId, Long id) {
        return schoolClassRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", id));
    }

    private AcademicYear findYear(Long schoolId, Long id) {
        return academicYearRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", id));
    }

    private ClassTeacherResponse toResponse(ClassTeacher c) {
        return new ClassTeacherResponse(c.getId(),
                c.getTeacher().getId(), c.getTeacher().getUser().getFullName(),
                c.getSchoolClass().getId(), c.getSchoolClass().getName(),
                c.getAcademicYear().getId(), c.getAcademicYear().getName());
    }

    private TeachingAssignmentResponse toResponse(TeachingAssignment t) {
        return new TeachingAssignmentResponse(t.getId(),
                t.getTeacher().getId(), t.getTeacher().getUser().getFullName(),
                t.getSchoolClass().getId(), t.getSchoolClass().getName(),
                t.getSubject().getId(), t.getSubject().getName(),
                t.getAcademicYear().getId(), t.getAcademicYear().getName());
    }
}
