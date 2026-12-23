package com.school.management.enrollment.mapper;

import com.school.management.enrollment.dto.EnrollmentResponse;
import com.school.management.enrollment.entity.Enrollment;

public class EnrollmentMapper {
    private EnrollmentMapper() {
    }

    public static EnrollmentResponse toResponse(Enrollment e) {
        return new EnrollmentResponse(e.getId(),
                e.getStudent().getId(), e.getStudent().getUser().getFullName(), e.getStudent().getAdmissionNo(),
                e.getSchoolClass().getId(), e.getSchoolClass().getName(),
                e.getAcademicYear().getId(), e.getAcademicYear().getName(),
                e.getRollNo());
    }
}
