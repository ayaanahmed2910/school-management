package com.school.management.assignment.dto;

public record ClassTeacherResponse(Long id, Long teacherId, String teacherName,
                                   Long schoolClassId, String className,
                                   Long academicYearId, String academicYearName) {
}
