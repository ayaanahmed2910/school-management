package com.school.management.user.service.impl;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.user.dto.CreateUserRequest;
import com.school.management.user.dto.UserResponse;
import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.mapper.UserMapper;
import com.school.management.user.repository.UserAccountRepository;
import com.school.management.user.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserAccountRepository userAccountRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse create(Long schoolId, CreateUserRequest request, boolean callerIsSuperAdmin) {
        // Rule 1: never create a Super Admin through the API
        if (request.role() == Role.SUPER_ADMIN) {
            throw new AccessDeniedException("A Super Admin cannot be created here");
        }
        // Rule 2: only the Super Admin can create School Admins
        if (request.role() == Role.SCHOOL_ADMIN && !callerIsSuperAdmin) {
            throw new AccessDeniedException("Only the Super Admin can create School Admins");
        }
        // Rule 3: students and teachers need a profile, so they have their own APIs
        if (request.role() == Role.STUDENT || request.role() == Role.TEACHER) {
            throw new BusinessRuleException("Use /students or /teachers to create this role");
        }
        if (request.role() == Role.PARENT) {         // a parent needs a child
            throw new BusinessRuleException("Add a parent on the page of their child");
        }
        if (userAccountRepository.existsByEmailIgnoreCase(request.email())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        UserAccount user = UserAccount.builder()
                .school(school)
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(request.role())
                .build();
        return UserMapper.toResponse(userAccountRepository.save(user));
    }

    @Override
    public List<UserResponse> list(Long schoolId) {
        return userAccountRepository.findBySchoolIdOrderByFullNameAsc(schoolId).stream()
                .map(UserMapper::toResponse)
                .toList();
    }
}
