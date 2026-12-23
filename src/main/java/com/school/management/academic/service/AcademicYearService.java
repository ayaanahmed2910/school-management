package com.school.management.academic.service;

import com.school.management.academic.dto.AcademicYearRequest;
import com.school.management.academic.dto.AcademicYearResponse;

import java.util.List;

public interface AcademicYearService {

    AcademicYearResponse create(Long schoolId, AcademicYearRequest request);

    List<AcademicYearResponse> list(Long schoolId);

    // Only ONE year can be current: switch all off, then this one on
    AcademicYearResponse makeCurrent(Long schoolId, Long yearId);
}
