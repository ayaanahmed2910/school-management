package com.school.management.user.service;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import com.school.management.user.dto.CreateUserRequest;
import com.school.management.user.dto.UserResponse;
import com.school.management.user.entity.Role;
import com.school.management.user.entity.UserAccount;
import com.school.management.user.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserAccountRepository userAccountRepository;
    private final SchoolRepository schoolRepository;
    private final PasswordEncoder passwordEncoder;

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
        return toResponse(userAccountRepository.save(user));
    }

    public List<UserResponse> list(Long schoolId) {
        return userAccountRepository.findBySchoolIdOrderByFullNameAsc(schoolId).stream()
                .map(this::toResponse)
                .toList();
    }

    private UserResponse toResponse(UserAccount u) {
        return new UserResponse(u.getId(), u.getEmail(), u.getFullName(), u.getRole().name(),
                u.isActive(), u.getSchool() == null ? null : u.getSchool().getId());
    }
}
