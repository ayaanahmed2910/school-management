package com.school.management.assignment.mapper;

import com.school.management.assignment.dto.TeachingAssignmentResponse;
import com.school.management.assignment.entity.TeachingAssignment;

public class TeachingAssignmentMapper {
    private TeachingAssignmentMapper() {
    }

    public static TeachingAssignmentResponse toResponse(TeachingAssignment t) {
        return new TeachingAssignmentResponse(t.getId(),
                t.getTeacher().getId(), t.getTeacher().getUser().getFullName(),
                t.getSchoolClass().getId(), t.getSchoolClass().getName(),
                t.getSubject().getId(), t.getSubject().getName(),
                t.getAcademicYear().getId(), t.getAcademicYear().getName());
    }
}
