package com.school.management.academic.service;

import com.school.management.academic.dto.GradeScaleRequest;
import com.school.management.academic.dto.GradeScaleResponse;

import java.math.BigDecimal;
import java.util.List;

public interface GradeScaleService {

    GradeScaleResponse create(Long schoolId, GradeScaleRequest request);

    List<GradeScaleResponse> list(Long schoolId);

    // Used later by report cards: 85.5 -> "A"
    String gradeFor(Long schoolId, BigDecimal percent);
}
