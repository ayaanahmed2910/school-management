package com.school.management.academic.mapper;

import com.school.management.academic.dto.AcademicYearResponse;
import com.school.management.academic.entity.AcademicYear;

public class AcademicYearMapper {
    private AcademicYearMapper() {
    }

    public static AcademicYearResponse toResponse(AcademicYear y) {
        return new AcademicYearResponse(y.getId(), y.getName(), y.getStartDate(),
                y.getEndDate(), y.isCurrent(), y.getVersion());
    }
}
