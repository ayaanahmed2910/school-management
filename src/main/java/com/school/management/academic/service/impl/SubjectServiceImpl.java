package com.school.management.academic.service.impl;

import com.school.management.academic.dto.SubjectRequest;
import com.school.management.academic.dto.SubjectResponse;
import com.school.management.academic.dto.SubjectUpdateRequest;
import com.school.management.academic.entity.Subject;
import com.school.management.academic.mapper.SubjectMapper;
import com.school.management.academic.repository.SubjectRepository;
import com.school.management.academic.service.SubjectService;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubjectServiceImpl implements SubjectService {

    private final SubjectRepository subjectRepository;
    private final SchoolRepository schoolRepository;

    @Override
    @Transactional
    public SubjectResponse create(Long schoolId, SubjectRequest request) {
        if (subjectRepository.existsBySchoolIdAndCode(schoolId, request.code())) {
            throw new DuplicateResourceException("Subject code already exists: " + request.code());
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        Subject subject = Subject.builder()
                .school(school)
                .code(request.code())
                .name(request.name())
                .build();
        return SubjectMapper.toResponse(subjectRepository.save(subject));
    }

    @Override
    public List<SubjectResponse> list(Long schoolId) {
        return subjectRepository.findBySchoolIdOrderByNameAsc(schoolId).stream()
                .map(SubjectMapper::toResponse)
                .toList();
    }

    @Override
    public SubjectResponse get(Long schoolId, Long id) {
        return SubjectMapper.toResponse(find(schoolId, id));
    }

    @Override
    @Transactional
    public SubjectResponse update(Long schoolId, Long id, SubjectUpdateRequest request) {
        Subject subject = find(schoolId, id);
        if (!subject.getVersion().equals(request.version())) {
            throw new ObjectOptimisticLockingFailureException(Subject.class, id);
        }
        if (!subject.getCode().equals(request.code())
                && subjectRepository.existsBySchoolIdAndCode(schoolId, request.code())) {
            throw new DuplicateResourceException("Subject code already exists: " + request.code());
        }
        subject.setCode(request.code());
        subject.setName(request.name());
        return SubjectMapper.toResponse(subjectRepository.saveAndFlush(subject));
    }

    @Override
    @Transactional
    public void delete(Long schoolId, Long id) {
        subjectRepository.delete(find(schoolId, id));
    }

    private Subject find(Long schoolId, Long id) {
        return subjectRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Subject", id));
    }
}
