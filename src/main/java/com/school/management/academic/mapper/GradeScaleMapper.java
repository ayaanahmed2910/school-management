package com.school.management.academic.mapper;

import com.school.management.academic.dto.GradeScaleResponse;
import com.school.management.academic.entity.GradeScale;

public class GradeScaleMapper {
    private GradeScaleMapper() {
    }

    public static GradeScaleResponse toResponse(GradeScale g) {
        return new GradeScaleResponse(g.getId(), g.getGrade(), g.getMinPercent());
    }
}
