package com.school.management.academic.service.impl;

import com.school.management.academic.dto.SchoolClassRequest;
import com.school.management.academic.dto.SchoolClassResponse;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.mapper.SchoolClassMapper;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.service.SchoolClassService;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SchoolClassServiceImpl implements SchoolClassService {

    private final SchoolClassRepository schoolClassRepository;
    private final SchoolRepository schoolRepository;

    @Override
    @Transactional
    public SchoolClassResponse create(Long schoolId, SchoolClassRequest request) {
        if (schoolClassRepository.existsBySchoolIdAndName(schoolId, request.name())) {
            throw new DuplicateResourceException("Class already exists: " + request.name());
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        SchoolClass schoolClass = SchoolClass.builder()
                .school(school)
                .name(request.name())
                .displayOrder(request.displayOrder())
                .build();
        return SchoolClassMapper.toResponse(schoolClassRepository.save(schoolClass));
    }

    @Override
    public List<SchoolClassResponse> list(Long schoolId) {
        return schoolClassRepository.findBySchoolIdOrderByDisplayOrderAsc(schoolId)
                .stream()
                .map(SchoolClassMapper::toResponse)
                .toList();
    }
}
