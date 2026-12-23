package com.school.management.academic.service.impl;

import com.school.management.academic.dto.AcademicYearRequest;
import com.school.management.academic.dto.AcademicYearResponse;
import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.mapper.AcademicYearMapper;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.service.AcademicYearService;
import com.school.management.common.exception.BusinessRuleException;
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
public class AcademicYearServiceImpl implements AcademicYearService {

    private final AcademicYearRepository academicYearRepository;
    private final SchoolRepository schoolRepository;

    @Override
    @Transactional
    public AcademicYearResponse create(Long schoolId, AcademicYearRequest request) {
        if (!request.endDate().isAfter(request.startDate())) {
            throw new BusinessRuleException("End date must be after start date");
        }
        if (academicYearRepository.existsBySchoolIdAndName(schoolId, request.name())) {
            throw new DuplicateResourceException("Academic year already exists: " + request.name());
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        AcademicYear year = AcademicYear.builder()
                .school(school)
                .name(request.name())
                .startDate(request.startDate())
                .endDate(request.endDate())
                .build();
        return AcademicYearMapper.toResponse(academicYearRepository.save(year));
    }

    @Override
    public List<AcademicYearResponse> list(Long schoolId) {
        return academicYearRepository.findBySchoolIdOrderByStartDateDesc(schoolId).stream()
                .map(AcademicYearMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public AcademicYearResponse makeCurrent(Long schoolId, Long yearId) {
        academicYearRepository.findByIdAndSchoolId(yearId, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", yearId));
        academicYearRepository.clearCurrent(schoolId);

        AcademicYear year = academicYearRepository.findByIdAndSchoolId(yearId, schoolId).orElseThrow();
        year.setCurrent(true);
        return AcademicYearMapper.toResponse(academicYearRepository.saveAndFlush(year));
    }
}
