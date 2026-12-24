package com.school.management.student.service.impl;

import com.school.management.assignment.service.TeacherAccess;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.student.dto.CreateStudentRequest;
import com.school.management.student.dto.StudentResponse;
import com.school.management.student.dto.UpdateStudentRequest;
import com.school.management.student.entity.Student;
import com.school.management.student.mapper.StudentMapper;
import com.school.management.student.repository.StudentRepository;
import com.school.management.student.service.StudentService;
import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentServiceImpl implements StudentService {

    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;
    private final TeacherAccess teacherAccess;

    @Override
    @Transactional   // ALL or NOTHING: account + profile together
    public StudentResponse create(Long schoolId, CreateStudentRequest request) {
        if (userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }
        if (studentRepository.existsBySchoolIdAndAdmissionNo(schoolId, request.admissionNo())) {
            throw new DuplicateResourceException("Admission number already exists: " + request.admissionNo());
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        // 1) the login account
        UserAccount user = userAccountRepository.save(UserAccount.builder()
                .school(school)
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(Role.STUDENT)
                .build());

        // 2) the student profile, linked to that account
        Student student = studentRepository.save(Student.builder()
                .school(school)
                .user(user)
                .admissionNo(request.admissionNo())
                .dateOfBirth(request.dateOfBirth())
                .gender(request.gender())
                .guardianName(request.guardianName())
                .guardianPhone(request.guardianPhone())
                .build());

        return StudentMapper.toResponse(student);
    }

    @Override
    public List<StudentResponse> list(Long schoolId) {
        // a teacher gets only the students of their own classes
        List<Student> students = teacherAccess.ownClassIds(schoolId)
                .map(classIds -> studentRepository.findInClassesThisYear(schoolId, classIds))
                .orElseGet(() -> studentRepository.findBySchoolIdOrderByAdmissionNoAsc(schoolId));
        return students.stream()
                .map(StudentMapper::toResponse)
                .toList();
    }

    @Override
    public StudentResponse get(Long schoolId, Long id) {
        return StudentMapper.toResponse(studentRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", id)));
    }

    @Override
    @Transactional
    public StudentResponse update(Long schoolId, Long id, UpdateStudentRequest request) {
        Student student = studentRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", id));
        UserAccount user = student.getUser();

        // someone else saved first
        if (!StudentMapper.version(student).equals(request.version())) {
            throw new ObjectOptimisticLockingFailureException(Student.class, id);
        }
        // check only what changed, or the student would clash with their own old value
        if (!user.getEmail().equalsIgnoreCase(request.email())
                && userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }
        if (!student.getAdmissionNo().equals(request.admissionNo())
                && studentRepository.existsBySchoolIdAndAdmissionNo(schoolId, request.admissionNo())) {
            throw new DuplicateResourceException("Admission number already exists: " + request.admissionNo());
        }

        user.setEmail(request.email().toLowerCase());
        user.setFullName(request.fullName());
        student.setAdmissionNo(request.admissionNo());
        student.setDateOfBirth(request.dateOfBirth());
        student.setGender(request.gender());
        student.setGuardianName(request.guardianName());
        student.setGuardianPhone(request.guardianPhone());
        return StudentMapper.toResponse(studentRepository.saveAndFlush(student));   // flush: so the new version is in the answer
    }
}
