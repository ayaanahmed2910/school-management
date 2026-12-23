package com.school.management.assignment.dto;

public record TeachingAssignmentResponse(Long id, Long teacherId, String teacherName,
                                         Long schoolClassId, String className,
                                         Long subjectId, String subjectName,
                                         Long academicYearId, String academicYearName) {
}
