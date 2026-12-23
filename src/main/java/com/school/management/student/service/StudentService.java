package com.school.management.student.service;

import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.student.dto.CreateStudentRequest;
import com.school.management.student.dto.StudentResponse;
import com.school.management.student.entity.Student;
import com.school.management.student.repository.StudentRepository;
import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;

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

        return toResponse(student);
    }

    public List<StudentResponse> list(Long schoolId) {
        return studentRepository.findBySchoolIdOrderByAdmissionNoAsc(schoolId).stream()
                .map(this::toResponse)
                .toList();
    }

    public StudentResponse get(Long schoolId, Long id) {
        return toResponse(studentRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", id)));
    }

    private StudentResponse toResponse(Student s) {
        UserAccount u = s.getUser();
        return new StudentResponse(s.getId(), u.getId(), u.getFullName(), u.getEmail(),
                s.getAdmissionNo(), s.getDateOfBirth(), s.getGender().name(),
                s.getGuardianName(), s.getGuardianPhone());
    }
}
