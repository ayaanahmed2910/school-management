package com.school.management.academic.service.impl;

import com.school.management.academic.dto.GradeScaleRequest;
import com.school.management.academic.dto.GradeScaleResponse;
import com.school.management.academic.entity.GradeScale;
import com.school.management.academic.mapper.GradeScaleMapper;
import com.school.management.academic.repository.GradeScaleRepository;
import com.school.management.academic.service.GradeScaleService;
import com.school.management.common.exception.BusinessRuleException;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.school.entity.School;
import com.school.management.school.repository.SchoolRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GradeScaleServiceImpl implements GradeScaleService {

    private final GradeScaleRepository gradeScaleRepository;
    private final SchoolRepository schoolRepository;

    @Override
    @Transactional
    public GradeScaleResponse create(Long schoolId, GradeScaleRequest request) {
        if (gradeScaleRepository.existsBySchoolIdAndGrade(schoolId, request.grade())) {
            throw new DuplicateResourceException("Grade already exists: " + request.grade());
        }
        if (gradeScaleRepository.existsBySchoolIdAndMinPercent(schoolId, request.minPercent())) {
            throw new DuplicateResourceException("Another grade already starts at " + request.minPercent() + "%");
        }
        School school = schoolRepository.findById(schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("School", schoolId));

        GradeScale saved = gradeScaleRepository.save(GradeScale.builder()
                .school(school).grade(request.grade()).minPercent(request.minPercent()).build());
        return GradeScaleMapper.toResponse(saved);
    }

    @Override
    public List<GradeScaleResponse> list(Long schoolId) {
        return gradeScaleRepository.findBySchoolIdOrderByMinPercentDesc(schoolId).stream()
                .map(GradeScaleMapper::toResponse)
                .toList();
    }

    @Override
    public String gradeFor(Long schoolId, BigDecimal percent) {
        return gradeScaleRepository
                .findFirstBySchoolIdAndMinPercentLessThanEqualOrderByMinPercentDesc(schoolId, percent)
                .map(GradeScale::getGrade)
                .orElseThrow(() -> new BusinessRuleException(
                        "No grade covers " + percent + "%. Add a grade starting at 0."));
    }
}
