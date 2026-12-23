package com.school.management.fee.mapper;

import com.school.management.fee.dto.FeeStructureResponse;
import com.school.management.fee.entity.FeeStructure;

public class FeeStructureMapper {
    private FeeStructureMapper() {
    }

    public static FeeStructureResponse toResponse(FeeStructure f) {
        return new FeeStructureResponse(f.getId(),
                f.getSchoolClass().getId(), f.getSchoolClass().getName(),
                f.getAcademicYear().getId(), f.getAcademicYear().getName(),
                f.getFeeType(), f.getAmountPerTerm());
    }
}
