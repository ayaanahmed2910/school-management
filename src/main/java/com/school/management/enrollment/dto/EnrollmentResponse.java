package com.school.management.enrollment.dto;

public record EnrollmentResponse(Long id, Long studentId, String studentName, String admissionNo,
                                 Long schoolClassId, String className,
                                 Long academicYearId, String academicYearName, int rollNo) {
}
