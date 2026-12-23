package com.school.management.academic.service;

import com.school.management.academic.dto.SchoolClassRequest;
import com.school.management.academic.dto.SchoolClassResponse;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.SchoolClassRepository;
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
public class SchoolClassService {

    private final SchoolClassRepository schoolClassRepository;
    private final SchoolRepository schoolRepository;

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
        return toResponse(schoolClassRepository.save(schoolClass));
    }

    public List<SchoolClassResponse> list(Long schoolId) {
        return schoolClassRepository.findBySchoolIdOrderByDisplayOrderAsc(schoolId).stream()
                .map(this::toResponse)
                .toList();
    }

    private SchoolClassResponse toResponse(SchoolClass c) {
        return new SchoolClassResponse(c.getId(), c.getName(), c.getDisplayOrder(), c.getVersion());
    }
}
