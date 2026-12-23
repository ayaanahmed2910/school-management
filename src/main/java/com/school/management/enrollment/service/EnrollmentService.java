package com.school.management.enrollment.service;

import com.school.management.enrollment.dto.EnrollmentRequest;
import com.school.management.enrollment.dto.EnrollmentResponse;

import java.util.List;

public interface EnrollmentService {

    EnrollmentResponse enroll(Long schoolId, EnrollmentRequest request);

    List<EnrollmentResponse> roster(Long schoolId, Long classId, Long yearId);
}
