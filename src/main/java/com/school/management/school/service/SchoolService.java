package com.school.management.school.service;

import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.dto.SchoolRequest;
import com.school.management.school.dto.SchoolResponse;
import com.school.management.school.dto.SchoolUpdateRequest;
import com.school.management.school.entity.School;
import com.school.management.school.mapper.SchoolMapper;
import com.school.management.school.repository.SchoolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SchoolService {

    private final SchoolRepository schoolRepository;

    @Transactional
    public SchoolResponse create(SchoolRequest request) {
        if (schoolRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("School code already exists: " + request.code());
        }
        School school = School.builder().code(request.code()).name(request.name()).build();
        return SchoolMapper.toResponse(schoolRepository.save(school));
    }

    public List<SchoolResponse> list() {
        return schoolRepository.findAll(Sort.by("name")).stream()
                .map(SchoolMapper::toResponse)
                .toList();
    }

    public SchoolResponse get(Long id) {
        return SchoolMapper.toResponse(find(id));
    }

    @Transactional
    public SchoolResponse update(Long id, SchoolUpdateRequest request) {
        School school = find(id);
        if (!school.getVersion().equals(request.version())) {
            throw new ObjectOptimisticLockingFailureException(School.class, id);
        }
        if (!school.getCode().equals(request.code()) && schoolRepository.existsByCode(request.code())) {
            throw new DuplicateResourceException("School code already exists: " + request.code());
        }
        school.setCode(request.code());
        school.setName(request.name());
        return SchoolMapper.toResponse(schoolRepository.saveAndFlush(school));
    }

    private School find(Long id) {
        return schoolRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("School", id));
    }
}
