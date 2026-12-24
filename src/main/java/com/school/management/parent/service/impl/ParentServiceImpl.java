package com.school.management.parent.service.impl;

import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.parent.dto.AddParentRequest;
import com.school.management.parent.dto.ChildResponse;
import com.school.management.parent.dto.ParentResponse;
import com.school.management.parent.entity.ParentStudent;
import com.school.management.parent.mapper.ParentMapper;
import com.school.management.parent.repository.ParentStudentRepository;
import com.school.management.parent.service.ParentService;
import com.school.management.school.entity.School;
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
public class ParentServiceImpl implements ParentService {

    private final ParentStudentRepository parentStudentRepository;
    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional   // ALL or NOTHING: account + link together
    public ParentResponse add(Long schoolId, Long studentId, AddParentRequest request) {
        Student student = findStudent(schoolId, studentId);

        // 1) the account: use the old one, or create a new one
        UserAccount parent = userAccountRepository.findByEmailIgnoreCase(request.email()).orElse(null);
        if (parent == null) {
            parent = createAccount(student.getSchool(), request);
        } else if (parent.getRole() != Role.PARENT || !schoolId.equals(parent.getSchool().getId())) {
            throw new DuplicateResourceException("Email already in use: " + request.email());
        } else if (parentStudentRepository.existsByParentIdAndStudentId(parent.getId(), studentId)) {
            throw new DuplicateResourceException("This parent is already linked to this student");
        }

        // 2) the link to the child
        return ParentMapper.toParent(parentStudentRepository.save(ParentStudent.builder()
                .school(student.getSchool()).parent(parent).student(student)
                .relation(request.relation()).build()));
    }

    private UserAccount createAccount(School school, AddParentRequest request) {
        if (isBlank(request.fullName()) || isBlank(request.password())) {
            throw new BusinessRuleException("This parent has no account yet. Please enter a name and a first password.");
        }
        return userAccountRepository.save(UserAccount.builder()
                .school(school)
                .email(request.email().toLowerCase())
                .passwordHash(passwordEncoder.encode(request.password()))
                .fullName(request.fullName())
                .role(Role.PARENT)
                .build());
    }

    @Override
    public List<ParentResponse> parentsOf(Long schoolId, Long studentId) {
        findStudent(schoolId, studentId);
        return parentStudentRepository.findBySchoolIdAndStudentIdOrderByIdAsc(schoolId, studentId).stream()
                .map(ParentMapper::toParent)
                .toList();
    }

    @Override
    @Transactional   // removes only the link: the account stays, there may be other children
    public void remove(Long schoolId, Long studentId, Long parentUserId) {
        parentStudentRepository.delete(parentStudentRepository
                .findBySchoolIdAndParentIdAndStudentId(schoolId, parentUserId, studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parent", parentUserId)));
    }

    @Override
    public List<ChildResponse> childrenOf(Long schoolId, Long parentUserId) {
        return parentStudentRepository.findBySchoolIdAndParentIdOrderByStudentAdmissionNoAsc(schoolId, parentUserId)
                .stream()
                .map(ParentMapper::toChild)
                .toList();
    }

    private Student findStudent(Long schoolId, Long studentId) {
        return studentRepository.findByIdAndSchoolId(studentId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Student", studentId));
    }

    private static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }
}
