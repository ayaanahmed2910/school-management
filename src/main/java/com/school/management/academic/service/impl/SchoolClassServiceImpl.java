package com.school.management.academic.service.impl;

import com.school.management.academic.dto.SchoolClassRequest;
import com.school.management.academic.dto.SchoolClassResponse;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.mapper.SchoolClassMapper;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.academic.service.SchoolClassService;
import com.school.management.assignment.service.TeacherAccess;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SchoolClassServiceImpl implements SchoolClassService {

    private final SchoolClassRepository schoolClassRepository;
    private final SchoolRepository schoolRepository;
    private final TeacherAccess teacherAccess;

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
        // a teacher gets only their own classes
        Set<Long> own = teacherAccess.ownClassIds(schoolId).orElse(null);
        return schoolClassRepository.findBySchoolIdOrderByDisplayOrderAsc(schoolId)
                .stream()
                .filter(c -> own == null || own.contains(c.getId()))
                .map(SchoolClassMapper::toResponse)
                .toList();
    }
}
