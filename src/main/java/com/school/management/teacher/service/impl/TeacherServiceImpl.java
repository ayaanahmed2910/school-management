package com.school.management.teacher.service.impl;

import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.teacher.dto.CreateTeacherRequest;
import com.school.management.teacher.dto.TeacherResponse;
import com.school.management.teacher.dto.UpdateTeacherRequest;
import com.school.management.teacher.entity.Teacher;
import com.school.management.teacher.mapper.TeacherMapper;
import com.school.management.teacher.repository.TeacherRepository;
import com.school.management.teacher.service.TeacherService;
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
public class TeacherServiceImpl implements TeacherService {

    private final TeacherRepository teacherRepository;
    private final UserAccountRepository userAccountRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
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

        return TeacherMapper.toResponse(teacher);
    }

    @Override
    public List<TeacherResponse> list(Long schoolId) {
        return teacherRepository.findBySchoolIdOrderByEmployeeNoAsc(schoolId).stream()
                .map(TeacherMapper::toResponse)
                .toList();
    }

    @Override
    public TeacherResponse get(Long schoolId, Long id) {
        return TeacherMapper.toResponse(teacherRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id)));
    }

    @Override
    @Transactional
    public TeacherResponse update(Long schoolId, Long id, UpdateTeacherRequest request) {
        Teacher teacher = teacherRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Teacher", id));
        UserAccount user = teacher.getUser();

        // someone else saved first
        if (!TeacherMapper.version(teacher).equals(request.version())) {
            throw new ObjectOptimisticLockingFailureException(Teacher.class, id);
        }
        // check only what changed, or the teacher would clash with their own old value
        if (!user.getEmail().equalsIgnoreCase(request.email())
                && userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }
        if (!teacher.getEmployeeNo().equals(request.employeeNo())
                && teacherRepository.existsBySchoolIdAndEmployeeNo(schoolId, request.employeeNo())) {
            throw new DuplicateResourceException("Employee number already exists: " + request.employeeNo());
        }

        user.setEmail(request.email().toLowerCase());
        user.setFullName(request.fullName());
        teacher.setEmployeeNo(request.employeeNo());
        teacher.setPhone(request.phone());
        teacher.setJoiningDate(request.joiningDate());
        return TeacherMapper.toResponse(teacherRepository.saveAndFlush(teacher));   // flush: so the new version is in the answer
    }
}
