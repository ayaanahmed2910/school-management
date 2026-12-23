package com.school.management.fee.service.impl;

import com.school.management.academic.entity.AcademicYear;
import com.school.management.academic.entity.SchoolClass;
import com.school.management.academic.repository.AcademicYearRepository;
import com.school.management.academic.repository.SchoolClassRepository;
import com.school.management.common.exception.DuplicateResourceException;
import com.school.management.common.exception.ResourceNotFoundException;
import com.school.management.fee.dto.FeeAmountUpdateRequest;
import com.school.management.fee.dto.FeeStructureRequest;
import com.school.management.fee.dto.FeeStructureResponse;
import com.school.management.fee.entity.FeeStructure;
import com.school.management.fee.mapper.FeeStructureMapper;
import com.school.management.fee.repository.FeeStructureRepository;
import com.school.management.fee.service.FeeStructureService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class FeeStructureServiceImpl implements FeeStructureService {

    private final FeeStructureRepository feeStructureRepository;
    private final SchoolClassRepository schoolClassRepository;
    private final AcademicYearRepository academicYearRepository;

    @Override
    @Transactional
    public FeeStructureResponse create(Long schoolId, FeeStructureRequest request) {
        SchoolClass schoolClass = schoolClassRepository.findByIdAndSchoolId(request.schoolClassId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Class", request.schoolClassId()));
        AcademicYear year = academicYearRepository.findByIdAndSchoolId(request.academicYearId(), schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Academic year", request.academicYearId()));
        String feeType = request.feeType().trim();

        // Rule: each fee type only once per class per year
        if (feeStructureRepository.existsBySchoolClassIdAndAcademicYearIdAndFeeTypeIgnoreCase(
                schoolClass.getId(), year.getId(), feeType)) {
            throw new DuplicateResourceException(schoolClass.getName() + " already has a fee called " + feeType);
        }

        FeeStructure saved = feeStructureRepository.save(FeeStructure.builder()
                .school(schoolClass.getSchool()).schoolClass(schoolClass).academicYear(year)
                .feeType(feeType).amountPerTerm(request.amountPerTerm()).build());
        return FeeStructureMapper.toResponse(saved);
    }

    @Override
    public List<FeeStructureResponse> list(Long schoolId, Long classId, Long yearId) {
        return feeStructureRepository
                .findBySchoolIdAndSchoolClassIdAndAcademicYearIdOrderByFeeTypeAsc(schoolId, classId, yearId)
                .stream().map(FeeStructureMapper::toResponse).toList();
    }

    @Override
    @Transactional
    public FeeStructureResponse updateAmount(Long schoolId, Long id, FeeAmountUpdateRequest request) {
        FeeStructure fee = feeStructureRepository.findByIdAndSchoolId(id, schoolId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee structure", id));
        fee.setAmountPerTerm(request.amountPerTerm());
        return FeeStructureMapper.toResponse(fee);
    }
}
