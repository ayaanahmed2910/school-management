package com.school.management.academic.service;

import com.school.management.academic.dto.SchoolClassRequest;
import com.school.management.academic.dto.SchoolClassResponse;

import java.util.List;

public interface SchoolClassService {

    SchoolClassResponse create(Long schoolId, SchoolClassRequest request);

    List<SchoolClassResponse> list(Long schoolId);
}
