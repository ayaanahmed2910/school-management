package com.school.management.teacher.service;

import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.teacher.dto.CreateTeacherRequest;
import com.school.management.teacher.dto.TeacherResponse;
import com.school.management.teacher.entity.Teacher;
import com.school.management.teacher.repository.TeacherRepository;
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
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserAccountRepository userAccountRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public TeacherResponse create(Long schoolId, CreateTeacherRequest request) {
        if (userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }
        if (teacherRepository.existsBySchoolIdAndEmployeeNo(schoolId, request.employeeNo())) {
            throw new DuplicateResourceException("Employee number already exists: " + request.employeeNo());
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        UserAccount user = userAccountRepository.save(UserAccount.builder()
                .school(school)
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(Role.TEACHER)
                .build());

        Teacher teacher = teacherRepository.save(Teacher.builder()
                .school(school)
                .user(user)
                .employeeNo(request.employeeNo())
                .phone(request.phone())
                .joiningDate(request.joiningDate())
                .build());

        return toResponse(teacher);
    }

    public List<TeacherResponse> list(Long schoolId) {
        return teacherRepository.findBySchoolIdOrderByEmployeeNoAsc(schoolId).stream()
                .map(this::toResponse)
                .toList();
    }

    public TeacherResponse get(Long schoolId, Long id) {
        return toResponse(teacherRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id)));
    }

    private TeacherResponse toResponse(Teacher t) {
        UserAccount u = t.getUser();
        return new TeacherResponse(t.getId(), u.getId(), u.getFullName(), u.getEmail(),
                t.getEmployeeNo(), t.getPhone(), t.getJoiningDate());
    }
}
